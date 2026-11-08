package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.exc.StreamWriteException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DatabindException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Vehiculos implements IVehiculos {
    private static final String FICHERO_VEHICULOS =  String.format("%s%s%s%s%s%s%s", "datos", File.separator, "ficheros", File.separator, "json", File.separator, "vehiculos.json");
    private static ObjectMapper mapper;
    private static Vehiculos instancia;

    private Vehiculos(){
        mapper = new ObjectMapper();
    }

    protected static Vehiculos getInstancia(){
        if(instancia == null){
            instancia = new Vehiculos();
        }
        return instancia;
    }

    @Override
    public void comenzar(){
    }

    @Override
    public void terminar(){
    }

    public List<Vehiculo> leer(){
        File fichero = new File(FICHERO_VEHICULOS);
        // lectura del json
        if(!fichero.exists()){  // Si fichero no existe
            return new ArrayList<>(); // Devuelve una lista vacia
        }

        try { // Abrir y leer un fichero puede fallar
            JsonNode raiz = mapper.readTree(fichero); // mapper.readTree(fichero) lee el JSON y lo representa como un árbol de nodos(JsonNode), fichero es el FICHERO_VEHICULOS que esta vacio

            if ( raiz != null && raiz.isArray()) { // Comprueba que el elemento principal es un array JSON
                return mapper.convertValue(
                        raiz,
                        new TypeReference<List<Vehiculo>>() {}
                );
            }
        }  catch (JsonProcessingException e) { // el json no se puede interpretar por alguna coma o algo mal puesto
            System.out.println("El JSON de vehículos no tiene un formato válido: " + e.getMessage());
        } catch (IOException e) { // problema de lectura o acceso al fichero por ejemplo, el disco o los permisos impiden leerlo
            System.out.println("No se pudo leer el fichero de vehiculos: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    public void escribir(List<Vehiculo> vehiculos){
        // Escritura del json
        File fichero = new File(FICHERO_VEHICULOS);

        try{
            if (fichero.getParentFile() != null) {
                fichero.getParentFile().mkdirs();
            }
            mapper.writerWithDefaultPrettyPrinter().writeValue(fichero, vehiculos );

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
    public List<Vehiculo>  get(){
        return leer();
    }
    @Override
    public void insertar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(vehiculo, "No se puede insertar un vehículo nulo.");
        List<Vehiculo> vehiculos = leer();

        if (vehiculos.contains(vehiculo)) {
            throw new TallerMecanicoExcepcion("Ya existe un vehículo con ese DNI.");
        }

        vehiculos.add(vehiculo);
        escribir(vehiculos);
    }
    @Override
    public Vehiculo buscar(Vehiculo vehiculo){
        Objects.requireNonNull(vehiculo, "No se puede buscar un vehículo nulo.");
        List<Vehiculo> vehiculos = leer();

        int indice = vehiculos.indexOf(vehiculo);
        return indice == -1 ? null : vehiculos.get(indice);
    }

    @Override
    public void borrar(Vehiculo vehiculo)throws TallerMecanicoExcepcion{
        Objects.requireNonNull(vehiculo, "No se puede borrar un vehículo nulo");

        List<Vehiculo> vehiculos = leer();
        boolean borrado = vehiculos.removeIf(c -> c.equals(vehiculo));
        if (!borrado) {
            throw new TallerMecanicoExcepcion("No existe ningún vehículo con esa matrícula.");
        }
        escribir(vehiculos);
    }
}
