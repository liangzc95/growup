package com.lzc.growup.growth;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonAlias;

@RestController
@RequestMapping("/api/growth-records")
public class GrowthRecordController {

    private static final Logger log = LoggerFactory.getLogger(GrowthRecordController.class);

    private final Map<Long, GrowthRecord> records = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong();

    public record GrowthRecord(Long id, String title, String content, String recordDate,
            @JsonAlias({"emotion", "mood", "moodTag", "emotionLabel", "emotion_tag"}) String emotionTag) {

        public GrowthRecord(Long id, String title, String content, String recordDate) {
            this(id, title, content, recordDate, null);
        }
    }

    @PostMapping
    public ResponseEntity<GrowthRecord> create(@RequestBody GrowthRecord request) {
        log.info("Creating growth record: title={}, recordDate={}, emotionTag={}", request.title(),
                request.recordDate(), request.emotionTag());
        long id = idGenerator.incrementAndGet();
        String recordDate = request.recordDate() != null ? request.recordDate() : LocalDate.now().toString();
        GrowthRecord record = new GrowthRecord(id, request.title(), request.content(), recordDate,
                request.emotionTag());
        records.put(id, record);
        log.info("Created growth record: id={}, title={}, recordDate={}, emotionTag={}", id, record.title(),
                record.recordDate(), record.emotionTag());
        return ResponseEntity.status(HttpStatus.CREATED).body(record);
    }

    @GetMapping
    public List<GrowthRecord> list(
            @RequestParam(name = "tag", required = false) String tag,
            @RequestParam(name = "emotionTag", required = false) String emotionTag) {
        String filterTag = normalizeFilterTag(tag);
        if (filterTag == null) {
            filterTag = normalizeFilterTag(emotionTag);
        }
        String resolvedTag = filterTag;
        log.info("Listing growth records: tag={}", resolvedTag);
        List<GrowthRecord> result = records.values().stream()
                .filter(record -> matchesTag(record, resolvedTag))
                .sorted(Comparator.comparing(GrowthRecord::id))
                .toList();
        log.info("Listed {} growth records: tag={}", result.size(), filterTag);
        return result;
    }

    public List<GrowthRecord> list() {
        return list(null, null);
    }

    private String normalizeFilterTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return null;
        }
        return tag.trim();
    }

    private boolean matchesTag(GrowthRecord record, String filterTag) {
        if (filterTag == null) {
            return true;
        }
        return record.emotionTag() != null && record.emotionTag().trim().equals(filterTag);
    }

    @GetMapping("/{id}")
    public ResponseEntity<GrowthRecord> get(@PathVariable Long id) {
        log.info("Getting growth record: id={}", id);
        GrowthRecord record = records.get(id);
        if (record == null) {
            log.warn("Growth record not found: id={}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Found growth record: id={}, title={}, recordDate={}, emotionTag={}", id, record.title(),
                record.recordDate(), record.emotionTag());
        return ResponseEntity.ok(record);
    }

    @PutMapping("/{id}")
    public ResponseEntity<GrowthRecord> update(@PathVariable Long id, @RequestBody GrowthRecord request) {
        log.info("Updating growth record: id={}, title={}, recordDate={}, emotionTag={}", id, request.title(),
                request.recordDate(), request.emotionTag());
        GrowthRecord updated = records.computeIfPresent(id, (key, existing) -> new GrowthRecord(
                id,
                request.title(),
                request.content(),
                request.recordDate() != null ? request.recordDate() : existing.recordDate(),
                request.emotionTag() != null ? request.emotionTag() : existing.emotionTag()
        ));
        if (updated == null) {
            log.warn("Growth record not found for update: id={}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Updated growth record: id={}, title={}, recordDate={}, emotionTag={}", id, updated.title(),
                updated.recordDate(), updated.emotionTag());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("Deleting growth record: id={}", id);
        GrowthRecord removed = records.remove(id);
        if (removed == null) {
            log.warn("Growth record not found for deletion: id={}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Deleted growth record: id={}", id);
        return ResponseEntity.noContent().build();
    }

    public List<GrowthRecord> findSameDayLastYear(LocalDate today) {
        LocalDate target = today.minusYears(1);
        return records.values().stream()
                .filter(record -> isSameDate(record.recordDate(), target))
                .sorted(Comparator.comparing(GrowthRecord::id))
                .toList();
    }

    private boolean isSameDate(String recordDate, LocalDate target) {
        if (recordDate == null || recordDate.isBlank()) {
            return false;
        }
        String value = recordDate.trim();
        try {
            return LocalDate.parse(value).equals(target);
        } catch (DateTimeParseException ignored) {
            return value.length() >= 10 && value.substring(0, 10).equals(target.toString());
        }
    }
}
