package notas_alumnos_cliente_servidor;

import java.net.*;
import java.io.*;
import java.util.*;

public class Servidor {

    private Socket socket;
    private ServerSocket serverSocket;
    private DataInputStream bufferDeEntrada = null;
    private DataOutputStream bufferDeSalida = null;
    final String COMANDO_TERMINACION = "salir()";

    // Nombre del alumno -> sus notas (no distingue mayúsculas de minúsculas)
    private final Map<String, List<Double>> alumnos = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public void levantarConexion(int puerto) {
        try {
            serverSocket = new ServerSocket(puerto);
            mostrarTexto("Esperando conexión entrante en el puerto " + puerto + "...\n");
            socket = serverSocket.accept();
            mostrarTexto("Conexión establecida con: " + socket.getInetAddress().getHostName() + "\n");
        } catch (Exception e) {
            mostrarTexto("Error en levantarConexion(): " + e.getMessage() + "\n");
            System.exit(0);
        }
    }

    public void flujos() {
        try {
            bufferDeEntrada = new DataInputStream(socket.getInputStream());
            bufferDeSalida = new DataOutputStream(socket.getOutputStream());
            bufferDeSalida.flush();
        } catch (IOException e) {
            mostrarTexto("Error en la apertura de flujos\n");
        }
    }

    public void recibirDatos() {
        try {
            while (true) {
                String mensaje = bufferDeEntrada.readUTF();
                if (mensaje.equalsIgnoreCase(COMANDO_TERMINACION)) {
                    break;
                }
                mostrarTexto("\n[Cliente] => " + mensaje);
                String respuesta = procesar(mensaje);
                enviar(respuesta);
                mostrarTexto("\n[Servidor respondió] => " + respuesta + "\n");
            }
        } catch (IOException e) {
            mostrarTexto("El cliente se ha desconectado\n");
        }
    }

    // Formato de los mensajes: ADD;nombre;nota  |  LISTA  |  ALUMNO;nombre  |  MEDIA
    public String procesar(String mensaje) {
        String[] partes = mensaje.split(";");
        switch (partes[0]) {
            case "ADD":
                return partes.length == 3 ? anadirNota(partes[1], partes[2]) : "Datos incompletos";
            case "LISTA":
                return listarNotas();
            case "ALUMNO":
                return partes.length == 2 ? notaAlumno(partes[1]) : "Datos incompletos";
            case "MEDIA":
                return calcularMedia();
            default:
                return "Comando no reconocido";
        }
    }

    public String anadirNota(String nombre, String texto) {
        try {
            double nota = Double.parseDouble(texto.trim().replace(',', '.'));
            if (!(nota >= 0 && nota <= 10)) {
                return "La nota debe estar entre 0 y 10";
            }
            alumnos.computeIfAbsent(nombre.trim(), k -> new ArrayList<>()).add(nota);
            return "Nota " + nota + " añadida a " + nombre.trim();
        } catch (NumberFormatException e) {
            return "La nota no es un número válido";
        }
    }

    private double media(List<Double> notas) {
        double suma = 0;
        for (double n : notas) {
            suma += n;
        }
        return suma / notas.size();
    }

    private String ficha(String nombre) {
        List<Double> notas = alumnos.get(nombre);
        return nombre + ": notas " + notas + " - media " + String.format("%.2f", media(notas));
    }

    public String listarNotas() {
        if (alumnos.isEmpty()) return "Todavía no hay notas";
        StringBuilder sb = new StringBuilder();
        for (String nombre : alumnos.keySet()) {
            sb.append("\n  ").append(ficha(nombre));
        }
        return sb.toString();
    }

    public String notaAlumno(String nombre) {
        if (!alumnos.containsKey(nombre.trim())) return "No existe el alumno " + nombre.trim();
        return ficha(nombre.trim());
    }

    // Media de la clase: media de las medias de cada alumno
    public String calcularMedia() {
        if (alumnos.isEmpty()) return "Todavía no hay notas";
        double suma = 0;
        for (List<Double> notas : alumnos.values()) {
            suma += media(notas);
        }
        return "La media de los " + alumnos.size() + " alumnos es: "
                + String.format("%.2f", suma / alumnos.size());
    }

    public void enviar(String s) {
        try {
            bufferDeSalida.writeUTF(s);
            bufferDeSalida.flush();
        } catch (IOException e) {
            mostrarTexto("Error en enviar(): " + e.getMessage() + "\n");
        }
    }

    public static void mostrarTexto(String s) {
        System.out.print(s);
    }

    public void cerrarConexion() {
        try {
            if (bufferDeEntrada != null) bufferDeEntrada.close();
            if (bufferDeSalida != null) bufferDeSalida.close();
            if (socket != null) socket.close();
            if (serverSocket != null) serverSocket.close();
        } catch (IOException e) {
            mostrarTexto("Excepción en cerrarConexion(): " + e.getMessage() + "\n");
        } finally {
            mostrarTexto("Servidor finalizado....\n");
            System.exit(0);
        }
    }

    public void ejecutarConexion(int puerto) {
        Thread hilo = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    levantarConexion(puerto);
                    flujos();
                    recibirDatos();
                } finally {
                    cerrarConexion();
                }
            }
        });
        hilo.start();
    }

    public static void main(String[] args) {
        Servidor s = new Servidor();
        Scanner sc = new Scanner(System.in);

        mostrarTexto("Ingresa el puerto [5050 por defecto]: ");
        String puerto = sc.nextLine();
        if (puerto.length() <= 0) puerto = "5050";
        s.ejecutarConexion(Integer.parseInt(puerto));
    }
}