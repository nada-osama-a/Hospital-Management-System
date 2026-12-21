package patterns.strategy;

import model.Patient.QueueEntry;

public class FifoStrategy implements QueueOrderingStrategy {

    @Override
    public int compare(QueueEntry a, QueueEntry b) {

        return a.getJoinedAt().compareTo(b.getJoinedAt());
    }
}
