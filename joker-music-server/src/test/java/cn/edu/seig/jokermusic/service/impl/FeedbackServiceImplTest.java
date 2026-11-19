package cn.edu.seig.jokermusic.service.impl;

import cn.edu.seig.jokermusic.constant.JwtClaimsConstant;
import cn.edu.seig.jokermusic.mapper.FeedbackMapper;
import cn.edu.seig.jokermusic.mapper.UserMapper;
import cn.edu.seig.jokermusic.model.dto.FeedbackHandleDTO;
import cn.edu.seig.jokermusic.model.entity.Feedback;
import cn.edu.seig.jokermusic.result.Result;
import cn.edu.seig.jokermusic.util.ThreadLocalUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceImplTest {

    @Mock
    private FeedbackMapper feedbackMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private FeedbackServiceImpl feedbackService;

    @BeforeEach
    void setAdminClaims() {
        ThreadLocalUtil.set(Map.of(JwtClaimsConstant.ADMIN_ID, 17L));
    }

    @AfterEach
    void clearClaims() {
        ThreadLocalUtil.remove();
    }

    @Test
    void resolvedFeedbackRequiresReply() {
        when(feedbackMapper.selectById(4L)).thenReturn(new Feedback());
        FeedbackHandleDTO request = new FeedbackHandleDTO();
        request.setStatus(2);
        request.setAdminReply("  ");

        Result result = feedbackService.handleFeedback(4L, request);

        assertEquals(1, result.getCode());
        verify(feedbackMapper, never()).updateHandling(any(), any(), any(), any(), any());
    }

    @Test
    void handlingStoresTrimmedReplyAndAdministrator() {
        when(feedbackMapper.selectById(4L)).thenReturn(new Feedback());
        when(feedbackMapper.updateHandling(any(), any(), any(), any(), any())).thenReturn(1);
        FeedbackHandleDTO request = new FeedbackHandleDTO();
        request.setStatus(2);
        request.setAdminReply("  已修复，请重新尝试  ");

        Result result = feedbackService.handleFeedback(4L, request);

        assertEquals(0, result.getCode());
        verify(feedbackMapper).updateHandling(
                eq(4L),
                eq(2),
                eq("已修复，请重新尝试"),
                eq(17L),
                any(LocalDateTime.class));
    }

    @Test
    void reopeningFeedbackClearsPreviousHandlingData() {
        when(feedbackMapper.selectById(4L)).thenReturn(new Feedback());
        when(feedbackMapper.updateHandling(any(), any(), any(), any(), any())).thenReturn(1);
        FeedbackHandleDTO request = new FeedbackHandleDTO();
        request.setStatus(0);

        Result result = feedbackService.handleFeedback(4L, request);

        assertEquals(0, result.getCode());
        verify(feedbackMapper).updateHandling(eq(4L), eq(0), isNull(), isNull(), isNull());
    }
}
