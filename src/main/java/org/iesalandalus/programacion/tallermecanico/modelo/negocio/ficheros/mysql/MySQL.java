package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySQL {
    private static final String HOST = "34.229.130.177:3306";
    private static final String ESQUEMA = "tallerMecanico";
    private static final String USUARIO = "root";
    private static final String CONTRASENA = "root";

    private static Connection conexion = null;

    private MySQL() {
        //Evitamos que se creen instancias
    }

    public static Connection getConexion()
    {

        if (conexion != null) {
            return conexion;
        }

        try {
            conexion = DriverManager.getConnection("jdbc:mysql://"+HOST+"/"+ESQUEMA,USUARIO,CONTRASENA);
            System.out.println("Conexión a MySQL realizada correctamente.");
        } catch (SQLException e) {
            throw new IllegalStateException("No se puede conectar con la base de datos: " + e.getMessage());
        }
        return conexion;
    }

    public static void cerrarConexion() {
        try {
            if (conexion != null) {
                conexion.close();
                conexion = null;
                System.out.println("Conexión a MySQL cerrada correctamente.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se puede cerrar la conexión con la base de datos: " + e.getMessage());
        }
    }
}
