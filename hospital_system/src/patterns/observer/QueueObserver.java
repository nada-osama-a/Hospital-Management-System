package patterns.observer;

import java.util.List;

import model.QueueEntry;

public interface QueueObserver {

    void onQueueUpdated(List<QueueEntry> queue);
}
