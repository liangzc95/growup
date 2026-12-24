package com.lzc.growup.index;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lzc.growup.growth.GrowthRecordController;
import com.lzc.growup.growth.GrowthRecordController.GrowthRecord;

@RestController
@RequestMapping("/index")
public class IndexController {

    private final GrowthRecordController growthRecordController;

    public IndexController(GrowthRecordController growthRecordController) {
        this.growthRecordController = growthRecordController;
    }

    @RequestMapping("/index")
    public String index() {
        System.out.println("首页访问！");

        List<GrowthRecord> lastYearRecords = growthRecordController.findSameDayLastYear(LocalDate.now());
        if (lastYearRecords.isEmpty()) {
            return "";
        }

        String details = lastYearRecords.stream()
                .map(this::describe)
                .filter(description -> description != null && !description.isBlank())
                .collect(Collectors.joining("、"));
        return details.isEmpty() ? "去年同日有记录事件" : "去年同日有记录事件：" + details;
    }

    private String describe(GrowthRecord record) {
        if (record.title() != null && !record.title().isBlank()) {
            return record.title();
        }
        if (record.content() != null && !record.content().isBlank()) {
            return record.content();
        }
        return record.recordDate();
    }
}
