package EjercicioCalculadora2;

import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Servidor {

    private Socket socket;
    private ServerSocket serverSocket;
    private DataInputStream bufferDeEntrada = null;
    private DataOutputStream bufferDeSalida = null;
    final String COMANDO_TERMINACION = "salir()";

    private final Path fichero = Paths.get("operaciones.txt");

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

    // Formato de los mensajes: OPERACION;numero1;numero2
    public String procesar(String mensaje) {
        String[] partes = mensaje.split(";");
        if (partes.length != 3) return "Datos incompletos";

        try {
            double a = Double.parseDouble(partes[1].trim().replace(',', '.'));
            double b = Double.parseDouble(partes[2].trim().replace(',', '.'));
            double resultado;
            String signo;

            switch (partes[0]) {
                case "SUMA":
                    resultado = a + b;
                    signo = "+";
                    break;
                case "RESTA":
                    resultado = a - b;
                    signo = "-";
                    break;
                case "PRODUCTO":
                    resultado = a * b;
                    signo = "*";
                    break;
                case "DIVISION":
                    if (b == 0) return "No se puede dividir entre cero";
                    resultado = a / b;
                    signo = "/";
                    break;
                default:
                    return "Comando no reconocido";
            }

            String operacion = a + " " + signo + " " + b + " = " + resultado;
            if (!guardarOperacion(operacion)) {
                return operacion + " (no se pudo guardar en el fichero)";
            }
            return operacion;
        } catch (NumberFormatException e) {
            return "Número no válido";
        }
    }

    // Añade la operación al final de operaciones.txt
    private boolean guardarOperacion(String operacion) {
        try {
            Files.write(fichero, Collections.singletonList(operacion), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (IOException e) {
            mostrarTexto("Error al guardar operaciones.txt: " + e.getMessage() + "\n");
            return false;
        }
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