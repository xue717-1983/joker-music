package cn.edu.seig.jokermusic.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class FeedbackDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 页码
     */
    @NotNull
    private Integer pageNum;

    /**
     * 每页数量
     */
    @NotNull
    private Integer pageSize;

    /**
     * 反馈内容关键字
     */
    private String keyword;

    /** Optional processing-state filter for administrators. */
    @Min(0)
    @Max(2)
    private Integer status;

}
