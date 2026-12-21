package patterns.strategy;

import model.Common.PriorityLevel;
import model.Patient.QueueEntry;

public class PriorityThenArrivalStrategy implements QueueOrderingStrategy {

    @Override
    public int compare(QueueEntry a, QueueEntry b) {

        int cmp = Integer.compare(
                b.getPriority().getValue(),
                a.getPriority().getValue());
        if (cmp != 0) {
            return cmp;
        }

        return a.getJoinedAt().compareTo(b.getJoinedAt());
    }
}
