package cn.edu.seig.jokermusic.enumeration;

import lombok.Getter;

@Getter
public enum FeedbackStatusEnum {

    PENDING(0, "待处理"),
    PROCESSING(1, "处理中"),
    RESOLVED(2, "已处理");

    private final Integer id;
    private final String description;

    FeedbackStatusEnum(Integer id, String description) {
        this.id = id;
        this.description = description;
    }
}
