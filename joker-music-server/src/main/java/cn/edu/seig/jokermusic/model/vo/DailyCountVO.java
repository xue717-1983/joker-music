package cn.edu.seig.jokermusic.model.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class DailyCountVO {

    private LocalDate trendDate;
    private Long total;
}
