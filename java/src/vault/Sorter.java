package vault;

/** CO4: QuickSort for complaints: highest priority first, older complaint first when priorities are equal. */
final class Sorter {
    private Sorter() { }

    static int compare(Ticket x, Ticket y) {
        int byPriority = Integer.compare(x.getPriority().code(), y.getPriority().code());
        return byPriority != 0 ? byPriority : Integer.compare(x.getId(), y.getId());
    }

    static void quickSort(Ticket[] a, int low, int high) {
        if (low >= high) return;

        int i = low;
        int j = high;
        Ticket pivot = a[(low + high) / 2];

        while (i <= j) {
            while (compare(a[i], pivot) < 0) i++;
            while (compare(a[j], pivot) > 0) j--;

            if (i <= j) {
                Ticket temp = a[i];
                a[i] = a[j];
                a[j] = temp;
                i++;
                j--;
            }
        }

        if (low < j) quickSort(a, low, j);
        if (i < high) quickSort(a, i, high);
    }
}
