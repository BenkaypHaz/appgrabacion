package app.uth.grabacion;
public class Video {
    private int id;
    private String ruta;
    private String fecha;

    public Video(int id, String ruta, String fecha) {
        this.id = id;
        this.ruta = ruta;
        this.fecha = fecha;
    }

    public int getId() { return id; }
    public String getRuta() { return ruta; }
    public String getFecha() { return fecha; }
}