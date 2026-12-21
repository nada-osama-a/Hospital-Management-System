package patterns.strategy;

import model.Common.PriorityLevel;
import model.Patient.QueueEntry;

public class PriorityThenArrivalStrategy implements QueueOrderingStrategy {

    @Override
    public int compare(QueueEntry a, QueueEntry b) {

        int aPriority = a.getPriority() == null
                ? PriorityLevel.NORMAL.getValue()
                : a.getPriority().getValue();
        int bPriority = b.getPriority() == null
                ? PriorityLevel.NORMAL.getValue()
                : b.getPriority().getValue();

        int cmp = Integer.compare(bPriority, aPriority);
        if (cmp != 0) {
            return cmp;
        }

        if (a.getJoinedAt() == null && b.getJoinedAt() == null) {
            return 0;
        }
        if (a.getJoinedAt() == null) {
            return 1;
        }
        if (b.getJoinedAt() == null) {
            return -1;
        }
        return a.getJoinedAt().compareTo(b.getJoinedAt());
    }
}
