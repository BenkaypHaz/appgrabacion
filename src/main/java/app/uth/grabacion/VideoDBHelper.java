package app.uth.grabacion;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.Cursor;
import java.util.ArrayList;
import java.util.List;

public class VideoDBHelper extends SQLiteOpenHelper {

    private static final String NOMBRE_BD = "videos.db";
    private static final int VERSION = 1;

    public VideoDBHelper(Context context) {
        super(context, NOMBRE_BD, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE videos (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ruta TEXT, " +
                "fecha TEXT)";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS videos");
        onCreate(db);
    }

    public List<Video> listarVideos() {
        List<Video> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, ruta, fecha FROM videos ORDER BY id DESC", null);
        while (c.moveToNext()) {
            int id = c.getInt(0);
            String ruta = c.getString(1);
            String fecha = c.getString(2);
            lista.add(new Video(id, ruta, fecha));
        }
        c.close();
        db.close();
        return lista;
    }

    public long guardarVideo(String ruta, String fecha) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put("ruta", ruta);
        valores.put("fecha", fecha);
        long id = db.insert("videos", null, valores);
        db.close();
        return id;
    }
}