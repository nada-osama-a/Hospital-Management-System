package patterns.strategy;

import model.QueueEntry;

import java.util.Comparator;

public interface QueueOrderingStrategy extends Comparator<QueueEntry> {
}
