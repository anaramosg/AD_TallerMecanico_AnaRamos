package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Clientes implements IClientes {
    private  static Clientes instancia;
    private Connection conexion;

    // Devuelve la instancia única de Clientes y la crea si aún no existe.
    protected static Clientes getInstancia(){
        if(instancia == null){
            instancia = new Clientes();
        }
        return instancia;
    }

    private Clientes(){
    }
    @Override
    public void comenzar(){
        conexion = MySQL.getConexion();
    }
    @Override
    public void terminar(){
        MySQL.cerrarConexion();
    }
    @Override
    public List<Cliente> get(){
        //Lista clientes
        List<Cliente> clientes = new ArrayList<>();

        //Consulta para obtener todos de clientes
        String sql = "SELECT nombre, dni, telefono FROM clientes";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet filas = sentencia.executeQuery()) {

            while (filas.next()) {
                String nombre = filas.getString("nombre");
                String dni = filas.getString("dni");
                String telefono = filas.getString("telefono");

                //Creamos el cliente y lo añadimos a la lista
               Cliente cliente = new Cliente(nombre, dni, telefono);
               clientes.add(cliente);
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido acceder a la lista: " + e.getMessage());
        }
        return clientes;
    }
    @Override
    public void insertar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede insertar un cliente nulo.");

        // Comprobamos que el cliente no exista
        if (buscar(cliente) != null) {
            throw new TallerMecanicoExcepcion("Ya existe un cliente con ese DNI.");
        }

        String sql = "INSERT INTO clientes (nombre, dni, telefono) VALUES (?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, cliente.getNombre());
            sentencia.setString(2, cliente.getDni());
            sentencia.setString(3, cliente.getTelefono());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido insertar el cliente: " + e.getMessage());
        }
    }
    @Override
    public Cliente modificar(Cliente cliente, String nombre, String telefono) throws TallerMecanicoExcepcion{
        Objects.requireNonNull(cliente, "No se puede modificar un cliente nulo.");

        Cliente clienteEncontrado = buscar(cliente);
        if (clienteEncontrado == null) {
            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        }

        if (nombre != null) {
            clienteEncontrado.setNombre(nombre);
        }
        if (telefono != null) {
            clienteEncontrado.setTelefono(telefono);
        }

        //Consulta
        String sql = "UPDATE clientes SET nombre = ?, telefono = ? WHERE dni = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, clienteEncontrado.getNombre());
            sentencia.setString(2, clienteEncontrado.getTelefono());
            sentencia.setString(3, clienteEncontrado.getDni());

            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido modificar los datos del cliente: " + e.getMessage());
        }
        return clienteEncontrado;
    }
    // hacer este metodo primero
    @Override
    public Cliente buscar(Cliente cliente){
        Objects.requireNonNull(cliente, "No se puede buscar un cliente nulo.");

        //Consulta
        String sql = "SELECT nombre, dni, telefono FROM clientes WHERE dni = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {    // 1. Prepara la conexion
            sentencia.setString(1, cliente.getDni());                      // 2. Establece el valor del parámetro (DNI) en la consulta
            try (ResultSet filas = sentencia.executeQuery()) {                                  // 3. Ejecuta y lee
                if (filas.next()) {
                    String nombre = filas.getString("nombre");
                    String dni = filas.getString("dni");
                    String telefono = filas.getString("telefono");

                    // Creamos el cliente y lo devolvemos
                    return new Cliente(nombre, dni, telefono);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido buscar al cliente: " + e.getMessage());
        }
        return null;
    }
    @Override
    public void borrar(Cliente cliente) throws TallerMecanicoExcepcion{
        Objects.requireNonNull(cliente, "No se puede borrar un cliente nulo.");

        if(buscar(cliente) == null){
            throw  new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        }

        // Cuenta todos los trabajos de un cliente
        String sqlTrabajos = "SELECT COUNT(*) FROM trabajos WHERE cliente = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sqlTrabajos)) {
            sentencia.setString(1, cliente.getDni());
            try (ResultSet filas = sentencia.executeQuery()) {
                filas.next();
                if(filas.getInt(1) > 0){
                    throw new TallerMecanicoExcepcion("No se puede borrar un cliente con trabajos asociados.");
                }
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido acceder a los trabajos del cliente: " + e.getMessage());
        }

        // Para borrar el cliente
        String sql = "DELETE FROM clientes WHERE dni = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, cliente.getDni());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("No se ha podido eliminar al cliente: "+ e.getMessage());
        }
    }
}
