package cn.edu.seig.jokermusic.service;

import cn.edu.seig.jokermusic.model.dto.FeedbackDTO;
import cn.edu.seig.jokermusic.model.dto.FeedbackHandleDTO;
import cn.edu.seig.jokermusic.model.entity.Feedback;
import cn.edu.seig.jokermusic.result.PageResult;
import cn.edu.seig.jokermusic.result.Result;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
public interface IFeedbackService extends IService<Feedback> {

    // 获取反馈列表
    Result<PageResult<Feedback>> getAllFeedbacks(FeedbackDTO feedbackDTO);

    // 获取当前用户提交的反馈
    Result<PageResult<Feedback>> getMyFeedbacks(FeedbackDTO feedbackDTO);

    // 更新反馈状态并回复用户
    Result handleFeedback(Long feedbackId, FeedbackHandleDTO feedbackHandleDTO);

    // 删除反馈
    Result deleteFeedback(Long feedbackId);

    // 批量删除反馈
    Result deleteFeedbacks(List<Long> feedbackIds);

    // 添加反馈
    Result addFeedback(String content);

}
