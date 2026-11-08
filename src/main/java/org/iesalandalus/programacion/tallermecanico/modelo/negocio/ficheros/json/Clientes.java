package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.exc.StreamWriteException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DatabindException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Clientes implements IClientes {
    private static final String FICHERO_CLIENTES = String.format("%s%s%s%s%s%s%s", "datos", File.separator, "ficheros", File.separator, "json", File.separator, "clientes.json");
    private static Clientes instancia;
    private static ObjectMapper mapper;

    private Clientes(){
        mapper = new ObjectMapper();
    }

    // Devuelve la instancia única de Clientes y la crea si aún no existe.
    protected static Clientes getInstancia(){
        if(instancia == null){
           instancia = new Clientes();
        }
        return instancia;
    }

    @Override
    public void comenzar(){
        // Los datos se leerán cuando se soliciten.
    }

    @Override
    public void terminar(){
        // Los cambios se guardan en el fichero en el momento de realizarlos.
    }

    public List<Cliente> leer(){
        File fichero = new File(FICHERO_CLIENTES);
        if(!fichero.exists()){  // Si fichero no existe
            return new ArrayList<>(); // Devuelve una lista vacia
        }

        try { // Abrir y leer un fichero puede fallar
            JsonNode raiz = mapper.readTree(fichero); // mapper.readTree(fichero) lee el JSON y lo representa como un árbol de nodos(JsonNode), fichero es el FICHERO_CLIENTES que esta vacio

            if (raiz != null && raiz.isArray()) { // Comprueba que el elemento principal es un array JSON
                return mapper.convertValue(
                        raiz,
                        new TypeReference<List<Cliente>>() {}
                );
            }
        }  catch (JsonProcessingException e) { // el json no se puede interpretar por alguna coma o algo mal puesto
            System.out.println("El JSON de clientes no tiene un formato válido: " + e.getMessage());
        } catch (IOException e) { // problema de lectura o acceso al fichero por ejemplo, el disco o los permisos impiden leerlo
            System.out.println("No se pudo leer el fichero de clientes: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    public void escribir(List<Cliente> clientes){
        // Escritura del json
        File fichero = new File(FICHERO_CLIENTES);

        try{
            if (fichero.getParentFile() != null) {
                fichero.getParentFile().mkdirs();
            }
            mapper.writerWithDefaultPrettyPrinter().writeValue(fichero, clientes );

        } catch ( StreamWriteException e) {
            System.out.println(" ERROR: El fichero json " + fichero.getName() + " presenta errores de sintaxis");
            System.out.println(e.getMessage());
        } catch(DatabindException e) {
            System.out.println("ERROR: El fichero json " + fichero.getName() + " presenta errores relacionados con el mapeo.");
            System.out.println(e.getMessage());
        } catch (IOException e) {
            System.out.println(" ERROR de entrada/salida en el fichero " + fichero.getName() );
            System.out.println(e.getMessage());
        }
    }

    @Override
    public List<Cliente>  get(){
        return leer();
    }

    @Override
    public void insertar(Cliente cliente)  throws TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede insertar un cliente nulo.");
        List<Cliente> clientes = leer();

        if (clientes.contains(cliente)) {
            throw new TallerMecanicoExcepcion("Ya existe un cliente con ese DNI.");
        }

        clientes.add(cliente);
        escribir(clientes);
    }

    @Override
    public Cliente modificar(Cliente cliente, String nombre, String telefono) throws  TallerMecanicoExcepcion {
        Objects.requireNonNull(cliente, "No se puede modificar un cliente nulo.");
        List<Cliente> clientes = leer();

        for (Cliente clienteEncontrado : clientes) {
            if (clienteEncontrado.equals(cliente)) {
                if (nombre != null) {
                    clienteEncontrado.setNombre(nombre);
                }
                if (telefono != null) {
                    clienteEncontrado.setTelefono(telefono);
                }
                escribir(clientes);
                return clienteEncontrado;
            }
        }
        throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
    }

    @Override
    public Cliente buscar(Cliente cliente){
        Objects.requireNonNull(cliente, "No se puede buscar un cliente nulo.");
        List<Cliente> clientes = leer();

        int indice = clientes.indexOf(cliente);

//        if (indice == -1){
//            return null;
//        } else{
//            clientes.get(indice);
//        }
        return indice == -1 ? null : clientes.get(indice);
    }

    @Override
    public void borrar(Cliente cliente) throws TallerMecanicoExcepcion{
        Objects.requireNonNull(cliente, "No se puede borrar un cliente nulo.");

        List<Cliente> clientes = leer();
//        int indice = clientes.indexOf(cliente);
//        if (indice == -1) {
//            throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
//        }
//        clientes.remove(indice);
//        escribir(clientes);
        boolean borrado = clientes.removeIf(c -> c.equals(cliente));
        if (!borrado) {
           throw new TallerMecanicoExcepcion("No existe ningún cliente con ese DNI.");
        }
        escribir(clientes);
    }

}
