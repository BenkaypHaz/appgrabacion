package app.uth.grabacion;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import android.app.AlertDialog;
import android.net.Uri;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private VideoView videoView;
    private Button btnGrabar, btnSalvar, btnVer;
    private File archivoVideo;
    private Uri uriVideo;

    private static final int PERMISO_CAMARA = 100;

    private final ActivityResultLauncher<Intent> grabarLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            // El video quedó guardado en archivoVideo, lo reproducimos
                            reproducirVideo();
                            Toast.makeText(this, "Video grabado y guardado en disco",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Grabación cancelada",
                                    Toast.LENGTH_SHORT).show();
                            archivoVideo = null;
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        videoView = findViewById(R.id.videoView);
        btnGrabar = findViewById(R.id.btnGrabar);
        btnSalvar = findViewById(R.id.btnSalvar);
        btnVer = findViewById(R.id.btnVer);

        btnGrabar.setOnClickListener(v -> verificarPermisoYGrabar());
        btnSalvar.setOnClickListener(v -> salvarEnBaseDatos());
        btnVer.setOnClickListener(v -> verGuardados());

    }

    private void verificarPermisoYGrabar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA);
        } else {
            grabarVideo();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISO_CAMARA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                grabarVideo();
            } else {
                Toast.makeText(this, "Se necesita permiso de cámara", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void grabarVideo() {
        archivoVideo = crearArchivoVideo();
        // URI segura para pasarle a la app de cámara
        uriVideo = FileProvider.getUriForFile(this,
                getPackageName() + ".fileprovider", archivoVideo);

        Intent intent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uriVideo);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        grabarLauncher.launch(intent);
    }

    private File crearArchivoVideo() {
        String nombre = "VIDEO_" +
                new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File carpeta = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        return new File(carpeta, nombre + ".mp4");
    }

    private void reproducirVideo() {
        if (archivoVideo != null && archivoVideo.exists()) {
            videoView.setVideoPath(archivoVideo.getAbsolutePath());
            videoView.setOnPreparedListener(mp -> {
                mp.start();
                videoView.requestFocus();
            });
        }
    }

    private void salvarEnBaseDatos() {
        if (archivoVideo == null || !archivoVideo.exists()) {
            Toast.makeText(this, "Primero graba un video", Toast.LENGTH_SHORT).show();
            return;
        }

        String rutaGaleria = guardarEnGaleria();
        if (rutaGaleria == null) {
            Toast.makeText(this, "No se pudo guardar en la galería", Toast.LENGTH_SHORT).show();
            return;
        }

        String fecha = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                .format(new java.util.Date());

        VideoDBHelper db = new VideoDBHelper(this);
        long id = db.guardarVideo(rutaGaleria, fecha);

        if (id != -1) {
            Toast.makeText(this, "Guardado en galería y BD (id " + id + ")", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Error al guardar en BD", Toast.LENGTH_SHORT).show();
        }

    }

    private String guardarEnGaleria() {
        try {
            String nombre = "VIDEO_" + System.currentTimeMillis() + ".mp4";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues valores = new ContentValues();
                valores.put(MediaStore.Video.Media.DISPLAY_NAME, nombre);
                valores.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                valores.put(MediaStore.Video.Media.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_MOVIES + "/MisVideos");

                Uri uri = getContentResolver().insert(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, valores);
                if (uri == null) return null;

                InputStream in = new FileInputStream(archivoVideo);
                OutputStream out = getContentResolver().openOutputStream(uri);
                copiar(in, out);
                return uri.toString();

            } else {
                File carpeta = new File(
                        android.os.Environment.getExternalStoragePublicDirectory(
                                android.os.Environment.DIRECTORY_MOVIES), "MisVideos");
                if (!carpeta.exists()) carpeta.mkdirs();
                File destino = new File(carpeta, nombre);

                InputStream in = new FileInputStream(archivoVideo);
                OutputStream out = new FileOutputStream(destino);
                copiar(in, out);

                sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE,
                        Uri.fromFile(destino)));
                return destino.getAbsolutePath();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void copiar(InputStream in, OutputStream out) throws Exception {
        byte[] buffer = new byte[4096];
        int leidos;
        while ((leidos = in.read(buffer)) > 0) {
            out.write(buffer, 0, leidos);
        }
        out.flush();
        out.close();
        in.close();
    }

    private void verGuardados() {
        VideoDBHelper db = new VideoDBHelper(this);
        final List<Video> lista = db.listarVideos();

        if (lista.isEmpty()) {
            Toast.makeText(this, "No hay videos guardados", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] items = new String[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            Video v = lista.get(i);
            items[i] = "ID " + v.getId() + "  •  " + v.getFecha();
        }

        new AlertDialog.Builder(this)
                .setTitle("Videos guardados (" + lista.size() + ")")
                .setItems(items, (dialog, which) -> {
                    Video seleccionado = lista.get(which);
                    reproducirGuardado(seleccionado.getRuta());
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void reproducirGuardado(String ruta) {
        try {
            if (ruta.startsWith("content://")) {
                videoView.setVideoURI(Uri.parse(ruta));
            } else {
                videoView.setVideoPath(ruta);
            }
            videoView.setOnPreparedListener(mp -> {
                MediaController mc = new MediaController(MainActivity.this);
                mc.setAnchorView(videoView);
                videoView.setMediaController(mc);
                mp.start();
            });
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo reproducir el video", Toast.LENGTH_SHORT).show();
        }
    }
}