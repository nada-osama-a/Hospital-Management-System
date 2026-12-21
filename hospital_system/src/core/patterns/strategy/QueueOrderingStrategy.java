package patterns.strategy;

import java.util.Comparator;

import model.Patient.QueueEntry;

public interface QueueOrderingStrategy extends Comparator<QueueEntry> {
}
