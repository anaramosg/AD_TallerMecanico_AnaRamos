package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.exc.StreamWriteException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DatabindException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.*;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

public class Trabajos implements ITrabajos {
    private static final String FICHERO_TRABAJOS = String.format("%s%s%s%s%s%s%s", "datos", File.separator, "ficheros", File.separator, "json", File.separator, "trabajos.json");
    private static Trabajos instancia;
    private static ObjectMapper mapper;

    private Trabajos(){
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }

    // Devuelve la instancia única de Trabajos y la crea si aún no existe.
    protected static Trabajos getInstancia(){
        if(instancia == null){
            instancia = new Trabajos();
        }
        return instancia;
    }
    @Override
    public void comenzar() {
    // Los datos se leerán cuando se soliciten.
    }

    public List<Trabajo>  leer() {
        File fichero = new File(FICHERO_TRABAJOS);
        if(!fichero.exists()) {  // Si fichero no existe
            return new ArrayList<>(); // Devuelve una lista vacia
        }
        try { // Abrir y leer un fichero puede fallar
            JsonNode raiz = mapper.readTree(fichero); // mapper.readTree(fichero) lee el JSON y lo representa como un árbol de nodos(JsonNode), fichero es el FICHERO_TRABAJOS que esta vacio

            if (raiz != null && raiz.isArray()) { // Comprueba que el elemento principal es un array JSON
                return mapper.convertValue(raiz, new TypeReference<List<Trabajo>>() {});
            }
        }  catch (JsonProcessingException e) { // el json no se puede interpretar por alguna coma o algo mal puesto
            System.out.println("El JSON de trabajos no tiene un formato válido: " + e.getMessage());
        } catch (IOException e) { // problema de lectura o acceso al fichero por ejemplo, el disco o los permisos impiden leerlo
            System.out.println("No se pudo leer el fichero de trabajos: " + e.getMessage());
        }
        return new ArrayList<>();
    }
    public void escribir(List<Trabajo> trabajos) {
        // Escritura del json
        File fichero = new File(FICHERO_TRABAJOS);

        try{
            if (fichero.getParentFile() != null) {
                fichero.getParentFile().mkdirs();
            }
            mapper.writerFor(new TypeReference<List<Trabajo>>() {}).withDefaultPrettyPrinter().writeValue(fichero, trabajos);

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
    public void terminar() {
        // Los cambios se guardan en el fichero en el momento de realizarlos.
    }

    @Override
    public List<Trabajo> get() {
        return leer();
    }

    @Override
    public List<Trabajo> get(Cliente cliente) {
        Objects.requireNonNull(cliente, "El cliente no puede ser nulo.");

        List<Trabajo> trabajosCliente = new ArrayList<>();

        for (Trabajo trabajo : leer()) {
            if (trabajo.getCliente().equals(cliente)) {
                trabajosCliente.add(trabajo);
            }
        }

        return trabajosCliente;
    }

    @Override
    public List<Trabajo> get(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "El vehículo no puede ser nulo.");

        List<Trabajo> trabajosVehiculo = new ArrayList<>();

        for (Trabajo trabajo : leer()) {
            if (trabajo.getVehiculo().equals(vehiculo)){
                trabajosVehiculo.add(trabajo);
            }
        }

        return trabajosVehiculo;
    }

    @Override
    public Map<TipoTrabajo, Integer> getEstadisticasMensuales(LocalDate mes) {
        Objects.requireNonNull(mes, "El mes no puede ser nulo.");
        Map<TipoTrabajo, Integer> estadisticas = inicializarEstadisticas();
        for (Trabajo trabajo : leer()) {
            LocalDate fecha = trabajo.getFechaInicio();
            if (fecha.getMonthValue() == mes.getMonthValue() && fecha.getYear() == mes.getYear()) {
                TipoTrabajo tipoTrabajo = TipoTrabajo.get(trabajo);
                estadisticas.put(tipoTrabajo, estadisticas.get(tipoTrabajo) + 1);
            }
        }
        return estadisticas;
    }

    private Map<TipoTrabajo, Integer> inicializarEstadisticas(){
        Map<TipoTrabajo, Integer> estadisticas = new EnumMap<>(TipoTrabajo.class);
        for (TipoTrabajo tipoTrabajo : TipoTrabajo.values()) {
            estadisticas.put(tipoTrabajo, 0);
        }
        return estadisticas;
    }

    private void comprobarTrabajo(List<Trabajo> trabajos,  Cliente cliente, Vehiculo vehiculo, LocalDate fechaInicio) throws TallerMecanicoExcepcion {
        for (Trabajo trabajo : trabajos) {
            if (!trabajo.estaCerrado()) {
                if (trabajo.getCliente().equals(cliente)) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo en curso.");
                }
                if (trabajo.getVehiculo().equals(vehiculo)) {
                    throw new TallerMecanicoExcepcion("El vehículo está actualmente en el taller.");
                }
            } else {
                if (trabajo.getCliente().equals(cliente) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El cliente tiene otro trabajo posterior.");
                }
                if (trabajo.getVehiculo().equals(vehiculo) && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion("El vehículo tiene otro trabajo posterior.");
                }
            }
        }
    }

    @Override
    public void insertar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede insertar un trabajo nulo.");

        List<Trabajo> trabajos = leer();
        comprobarTrabajo(trabajos, trabajo.getCliente(), trabajo.getVehiculo(), trabajo.getFechaInicio());

        trabajos.add(trabajo);
        escribir(trabajos);
    }

    @Override
    public Trabajo anadirHoras(Trabajo trabajo, int horas) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir horas a un trabajo nulo.");

        List<Trabajo> trabajos = leer();
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajos, trabajo.getVehiculo());
        trabajoEncontrado.anadirHoras(horas);
        escribir(trabajos);

        return trabajoEncontrado;
    }

    private Trabajo getTrabajoAbierto(List<Trabajo> trabajos, Vehiculo vehiculo) throws TallerMecanicoExcepcion{
        Objects.requireNonNull(vehiculo, "No puedo operar sobre un vehículo nulo.");
        for (Trabajo trabajo : trabajos) {
            if (trabajo.getVehiculo().equals(vehiculo) && !trabajo.estaCerrado()) {
                return trabajo;
            }
        }
        throw new TallerMecanicoExcepcion("No existe ningún trabajo abierto para dicho vehículo.");
    }

    @Override
    public Trabajo anadirPrecioMaterial(Trabajo trabajo, float precioMaterial) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo añadir precio del material a un trabajo nulo.");

        List<Trabajo> trabajos = leer();
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajos, trabajo.getVehiculo());

        if (trabajoEncontrado instanceof Mecanico mecanico) {
            mecanico.anadirPrecioMaterial(precioMaterial);
        } else {
            throw new TallerMecanicoExcepcion("No se puede añadir precio al material para este tipo de trabajos.");
        }

        escribir(trabajos);
        return trabajoEncontrado;
    }

    @Override
    public Trabajo cerrar(Trabajo trabajo, LocalDate fechaFin) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No puedo cerrar un trabajo nulo.");
        List<Trabajo> trabajos = leer();
        Trabajo trabajoEncontrado = getTrabajoAbierto(trabajos, trabajo.getVehiculo());
        trabajoEncontrado.cerrar(fechaFin);
        escribir(trabajos); // guarda la lista modificada antes de devolver el trabajo
        return trabajoEncontrado;
    }

    @Override
    public Trabajo buscar(Trabajo trabajo) {
        Objects.requireNonNull(trabajo, "No se puede buscar un trabajo nulo.");
        List<Trabajo> trabajos = leer();

        int indice = trabajos.indexOf(trabajo);
//        if (indice == -1){
//            return null;
//        } else{
//            trabajos.get(indice);
//        }
        return indice == -1 ? null : trabajos.get(indice);
    }

    @Override
    public void borrar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(trabajo, "No se puede borrar un trabajo nulo.");

        List<Trabajo> trabajos = leer();
//        int indice = clientes.indexOf(trabajo);
//        if (indice == -1) {
//            throw new TallerMecanicoExcepcion("No existe ningún trabajo igual.");
//        }
//        trabajos.remove(indice);
//        escribir(trabajos);
        boolean borrado = trabajos.removeIf(c -> c.equals(trabajo));
        if (!borrado) {
            throw new TallerMecanicoExcepcion("No existe ningún trabajo igual.");
        }
        escribir(trabajos);
    }
}
