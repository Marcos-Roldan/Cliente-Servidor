package notas_alumnos_cliente_servidor;

import java.net.*;
import java.io.*;
import java.util.Scanner;

public class Cliente {
    private Socket socket;
    private DataInputStream bufferDeEntrada = null;
    private DataOutputStream bufferDeSalida = null;
    private final Scanner teclado;
    final String COMANDO_TERMINACION = "salir()";

    public Cliente(Scanner teclado) {
        this.teclado = teclado;
    }

    public void levantarConexion(String ip, int puerto) {
        try {
            socket = new Socket(ip, puerto);
            mostrarTexto("Conectado a: " + socket.getInetAddress().getHostName());
        } catch (Exception e) {
            mostrarTexto("Excepción al levantar conexión: " + e.getMessage());
            System.exit(0);
        }
    }

    public static void mostrarTexto(String s) {
        System.out.println(s);
    }

    public void abrirFlujos() {
        try {
            bufferDeEntrada = new DataInputStream(socket.getInputStream());
            bufferDeSalida = new DataOutputStream(socket.getOutputStream());
            bufferDeSalida.flush();
        } catch (IOException e) {
            mostrarTexto("Error en la apertura de flujos");
        }
    }

    public void enviar(String s) throws IOException {
        bufferDeSalida.writeUTF(s);
        bufferDeSalida.flush();
    }

    // Envía una petición y espera la respuesta del servidor
    private void pedir(String peticion) throws IOException {
        enviar(peticion);
        mostrarTexto("[Respuesta del Servidor] => " + bufferDeEntrada.readUTF());
    }

    // Lee del teclado. Si se escribe salir(), termina el programa
    private String preguntar(String texto) throws IOException {
        System.out.print(texto);
        String respuesta = teclado.nextLine().trim();
        if (respuesta.equalsIgnoreCase(COMANDO_TERMINACION)) {
            enviar(COMANDO_TERMINACION);
            cerrarConexion();
            System.exit(0);
        }
        return respuesta;
    }

    private boolean nombreValido(String nombre) {
        if (nombre.isEmpty() || nombre.contains(";")) {
            mostrarTexto("Nombre no válido");
            return false;
        }
        return true;
    }

    public void menu() {
        try {
            while (true) {
                mostrarTexto("\n--- GESTOR DE NOTAS ---");
                mostrarTexto("1. Añadir nota (nombre y nota)");
                mostrarTexto("2. Ver todas las notas");
                mostrarTexto("3. Ver la nota de un alumno");
                mostrarTexto("4. Ver la media de los alumnos");
                mostrarTexto("Escribe salir() para terminar");

                switch (preguntar("Opción: ")) {
                    case "1": {
                        String nombre = preguntar("Nombre: ");
                        if (!nombreValido(nombre)) break;
                        String nota = preguntar("Nota (0-10): ");
                        if (nota.isEmpty() || nota.contains(";")) {
                            mostrarTexto("Nota no válida");
                            break;
                        }
                        pedir("ADD;" + nombre + ";" + nota);
                        break;
                    }
                    case "2":
                        pedir("LISTA");
                        break;
                    case "3": {
                        String nombre = preguntar("Nombre: ");
                        if (nombreValido(nombre)) pedir("ALUMNO;" + nombre);
                        break;
                    }
                    case "4":
                        pedir("MEDIA");
                        break;
                    default:
                        mostrarTexto("Opción no válida");
                }
            }
        } catch (IOException e) {
            mostrarTexto("Conexión cerrada por el servidor.");
        }
    }

    public void cerrarConexion() {
        try {
            if (bufferDeEntrada != null) bufferDeEntrada.close();
            if (bufferDeSalida != null) bufferDeSalida.close();
            if (socket != null) socket.close();
            mostrarTexto("Conexión terminada");
        } catch (IOException e) {
            mostrarTexto("IOException on cerrarConexion()");
        }
    }

    public static void main(String[] argumentos) {
        Scanner escaner = new Scanner(System.in);
        Cliente cliente = new Cliente(escaner);

        mostrarTexto("Ingresa la IP: [localhost por defecto] ");
        String ip = escaner.nextLine();
        if (ip.length() <= 0) ip = "localhost";

        mostrarTexto("Puerto: [5050 por defecto] ");
        String puerto = escaner.nextLine();
        if (puerto.length() <= 0) puerto = "5050";

        cliente.levantarConexion(ip, Integer.parseInt(puerto));
        cliente.abrirFlujos();
        cliente.menu();
        cliente.cerrarConexion();
    }
}