import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A simple generic container used to store data in memory.
 * T is the type of item stored, for example:
 *   DataStore<Question> questionStore
 *   DataStore<QuizResult> resultStore
 */
public class DataStore<T> {

    private final List<T> items = new ArrayList<>();

    public void add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        items.add(item);
    }

    public T get(int index) {
        if (index < 0 || index >= items.size()) {
            throw new IndexOutOfBoundsException("Invalid item index: " + index);
        }
        return items.get(index);
    }

    public T remove(int index) {
        if (index < 0 || index >= items.size()) {
            throw new IndexOutOfBoundsException("Invalid item index: " + index);
        }
        return items.remove(index);
    }

    // Returns a read-only copy of the stored items.
    public List<T> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
