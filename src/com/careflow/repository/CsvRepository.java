package com.careflow.repository;

import com.careflow.util.Messages;
import com.careflow.exception.DataFormatException;
import com.careflow.model.Identifiable;
import com.careflow.util.Csv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Template Method pattern: this class fixes the algorithm shared by every
 * table (keep entities in memory, turn them into CSV lines and back, skip
 * damaged lines when loading) and leaves only the two row-mapping steps,
 * {@link #toRow} and {@link #fromRow}, to the concrete repositories.
 *
 * <p>The class never touches the file system; {@link DataStore} does that.
 * Keeping mapping and I/O apart makes each easy to test and to replace.
 */
public abstract class CsvRepository<T extends Identifiable> implements Repository<T> {

    private final String tableName;
    private final String prefix;
    private final int firstNumber;
    private final int width;
    private final Map<String, T> items = new LinkedHashMap<>();

    protected CsvRepository(String tableName, String prefix, int firstNumber, int width) {
        this.tableName = tableName;
        this.prefix = prefix;
        this.firstNumber = firstNumber;
        this.width = width;
    }

    // ---- steps supplied by subclasses -------------------------------------

    protected abstract String[] header();

    protected abstract String[] toRow(T entity);

    protected abstract T fromRow(Row row);

    // ---- Repository contract ----------------------------------------------

    @Override
    public Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items.values());
    }

    @Override
    public List<T> find(Predicate<? super T> filter) {
        List<T> result = new ArrayList<>();
        for (T item : items.values()) {
            if (filter.test(item)) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public void save(T entity) {
        items.put(entity.id(), entity);
    }

    /** For subclasses that retire old rows (for example the activity feed). */
    protected final void remove(String id) {
        items.remove(id);
    }

    /** Removes every row matching the filter and returns how many were removed. */
    final int removeIf(Predicate<T> filter) {
        int before = items.size();
        items.values().removeIf(filter);
        return before - items.size();
    }

    @Override
    public int count() {
        return items.size();
    }

    @Override
    public String nextId() {
        int max = firstNumber - 1;
        for (String id : items.keySet()) {
            if (id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // ids that do not follow the pattern are simply not counted
                }
            }
        }
        return prefix + String.format("%0" + width + "d", max + 1);
    }

    // ---- storage side, used by DataStore ----------------------------------

    public final String tableName() {
        return tableName;
    }

    final List<String> serialize() {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.formatLine(header()));
        for (T item : items.values()) {
            lines.add(Csv.formatLine(toRow(item)));
        }
        return lines;
    }

    /**
     * Replaces the table content with the given lines. Damaged lines are
     * skipped and described in {@code warnings}; one bad row never blocks the
     * rest of the table.
     */
    final void deserialize(List<String> lines, List<String> warnings) {
        items.clear();
        for (int i = 1; i < lines.size(); i++) { // line 0 is the header
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            try {
                T entity = fromRow(new Row(Csv.parseLine(line)));
                if (items.containsKey(entity.id())) {
                    warnings.add(Messages.get("csv-repository.line-skipped-id-appears-twice", tableName, (i + 1), entity.id()));
                    continue;
                }
                items.put(entity.id(), entity);
            } catch (DataFormatException | IllegalArgumentException | NullPointerException e) {
                warnings.add(Messages.get("csv-repository.line-skipped", tableName, (i + 1), e.getMessage()));
            }
        }
    }
}
