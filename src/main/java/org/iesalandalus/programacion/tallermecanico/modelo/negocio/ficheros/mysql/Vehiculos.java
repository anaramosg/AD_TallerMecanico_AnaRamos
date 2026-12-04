package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Vehiculos implements IVehiculos {
    private static Vehiculos instancia;
    private Connection conexion;

    protected static Vehiculos getInstancia(){
        if(instancia == null){
            instancia = new Vehiculos();
        }
        return instancia;
    }

    private Vehiculos(){
    }

    @Override
    public void comenzar() {
        conexion = MySQL.getConexion();
    }

    @Override
    public void terminar() {
        MySQL.cerrarConexion();
    }

    @Override
    public List<Vehiculo> get() {
        //Lista vehiculos
        List<Vehiculo> vehiculos = new ArrayList<>();

        //Consulta para obtener todos de vehiculos
        String sql = "SELECT marca, modelo, matricula FROM vehiculos";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet filas = sentencia.executeQuery()) {

            while (filas.next()) {
                String marca = filas.getString("marca");
                String modelo = filas.getString("modelo");
                String matricula = filas.getString("matricula");

                //Creamos el vehículo y lo añadimos a la lista
                Vehiculo vehiculo = new Vehiculo(marca, modelo, matricula);
                vehiculos.add(vehiculo);
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido acceder a la lista: " + e.getMessage());
        }
        return vehiculos;
    }

    @Override
    public void insertar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede insertar un vehículo nulo.");

        // Comprobamos que el vehículo no exista
        if (buscar(vehiculo) != null) {
            throw new TallerMecanicoExcepcion("Ya existe un vehículo con esa matrícula.");
        }

        String sql = "INSERT INTO vehiculos (marca, modelo, matricula) VALUES (?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, vehiculo.marca());
            sentencia.setString(2, vehiculo.modelo());
            sentencia.setString(3, vehiculo.matricula());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido insertar el vehículo: " + e.getMessage());
        }
    }

    @Override
    public Vehiculo buscar(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "No se puede buscar un vehículo nulo.");

        //Consulta
        String sql = "SELECT marca, modelo, matricula FROM vehiculos WHERE matricula = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {    // 1. Prepara la conexion
            sentencia.setString(1, vehiculo.matricula());                // 2. Establece el valor del parámetro (matricula) en la consulta
            try (ResultSet filas = sentencia.executeQuery()) {                                  // 3. Ejecuta y lee
                if (filas.next()) {
                    String marca = filas.getString("marca");
                    String modelo = filas.getString("modelo");
                    String matricula = filas.getString("matricula");

                    // Creamos el vehículo y lo devolvemos
                    return new Vehiculo(marca, modelo, matricula);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido buscar el vehículo: " + e.getMessage());
        }
        return null;
    }

    @Override
    public void borrar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede borrar un vehículo nulo.");

        if(buscar(vehiculo) == null){
            throw  new TallerMecanicoExcepcion("No existe ningún vehículo con esa matrícula.");
        }

        // Cuenta todos los trabajos de un vehículo
        String sqlTrabajos = "SELECT COUNT(*) FROM trabajos WHERE vehiculo = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sqlTrabajos)) {
            sentencia.setString(1, vehiculo.matricula());
            try (ResultSet filas = sentencia.executeQuery()) {
                filas.next();
                if(filas.getInt(1) > 0){
                    throw new TallerMecanicoExcepcion("No se puede borrar un vehículo con trabajos asociados.");
                }
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido acceder a los trabajos del vehículo:  " + e.getMessage());
        }

        // Para borrar el vehículo
        String sql = "DELETE FROM vehiculos WHERE matricula = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, vehiculo.matricula());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido eliminar al vehículo: "+ e.getMessage());
        }
    }
}
