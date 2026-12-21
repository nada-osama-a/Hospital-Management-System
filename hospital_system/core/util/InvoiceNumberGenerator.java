package util;

public class InvoiceNumberGenerator {

    private int nextNumber;

    public InvoiceNumberGenerator(int startNumber) {
        this.nextNumber = startNumber;
    }

    public int generateNextNumber() {
        return nextNumber++;
    }
}