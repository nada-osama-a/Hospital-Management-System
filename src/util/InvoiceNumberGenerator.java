package util;

public class InvoiceNumberGenerator {

    private int nextNumber;

    public InvoiceNumberGenerator() {
        this.nextNumber = 1;
    }

    public int generateNextNumber() {
        return nextNumber++;
    }
}
