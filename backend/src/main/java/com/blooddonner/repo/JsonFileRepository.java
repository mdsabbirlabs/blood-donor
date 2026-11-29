package com.blooddonner.repo;

import com.blooddonner.model.HasId;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.type.CollectionType;
import java.io.File;
import java.util.*;

/** In-memory map that is saved to data/<name>.json after every change. */
public abstract class JsonFileRepository<T extends HasId> implements Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();
    private final File file;
    private final CollectionType listType;
    private final ObjectMapper mapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    protected JsonFileRepository(String name, Class<T> type) {
        this.file = new File("data/" + name + ".json");
        this.listType = mapper.getTypeFactory().constructCollectionType(List.class, type);
        load();
    }

    private void load() {
        try {
            file.getParentFile().mkdirs();
            if (file.exists() && file.length() > 0) {
                List<T> list = mapper.readValue(file, listType);
                list.forEach(i -> items.put(i.getId(), i));
            }
        } catch (Exception e) { throw new RuntimeException("Cannot read " + file, e); }
    }

    private void persist() {
        try { mapper.writerFor(listType).withDefaultPrettyPrinter().writeValue(file, new ArrayList<>(items.values())); }
        catch (Exception e) { throw new RuntimeException("Cannot write " + file, e); }
    }

    @Override public synchronized T save(T item) { items.put(item.getId(), item); persist(); return item; }
    @Override public synchronized Optional<T> findById(String id) { return Optional.ofNullable(items.get(id)); }
    @Override public synchronized void delete(String id) { if (items.remove(id) != null) persist(); }
    @Override public synchronized List<T> findAll() { return new ArrayList<>(items.values()); }
}
