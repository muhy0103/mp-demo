package com.hmall.search;

import com.hmall.api.dto.ItemIndexQueue;
import com.hmall.api.dto.ItemIndexSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class CatalogSync {
    private final ElasticCatalog index;
    private final IndexSource source;
    private volatile boolean imported;

    @Scheduled(fixedDelayString = "${hm.search.import-retry-ms:10000}")
    public void initialImport() {
        if (!imported) {
            long processed = importAll();
            log.info("搜索索引初始化完成，已处理 {} 条商品记录", processed);
        }
    }

    public synchronized long importAll() {
        index.ensureIndex();
        long after = 0;
        long processed = 0;
        while (true) {
            List<ItemIndexSnapshot> batch = source.scan(after, 200);
            if (batch.isEmpty()) {
                break;
            }
            index.write(batch);
            processed += batch.size();
            after = batch.get(batch.size() - 1).getId();
        }
        index.refresh();
        imported = true;
        return processed;
    }

    @RabbitListener(queuesToDeclare = @Queue(value = ItemIndexQueue.NAME, durable = "true"),
            containerFactory = "itemIndexListenerFactory")
    public void changed(String id) {
        if (!imported) {
            index.ensureIndex();
        }
        ItemIndexSnapshot current = source.one(Long.parseLong(id));
        index.write(List.of(current));
    }
}
