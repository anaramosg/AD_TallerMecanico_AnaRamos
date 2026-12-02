package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.sql.Connection;
import java.util.List;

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

    public void comenzar(){
        // Los datos se leerán cuando se soliciten
    }

    public void terminar(){
        // Los cambios se guardan en el fichero en el momento de realizarlos.
    }

    public List<Cliente> get(){
        return null;
    }

    public void insertar(Cliente cliente){
        throw new UnsupportedOperationException();
    }

    public Cliente modificar(Cliente cliente, String nombre, String telefono){
        throw new UnsupportedOperationException();
    }

    public Cliente buscar(Cliente cliente){
        return  null;
    }

    public Cliente borrar(Cliente cliente){
        return  null;
    }
}
