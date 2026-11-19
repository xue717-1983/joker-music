package cn.edu.seig.jokermusic.controller;


import cn.edu.seig.jokermusic.model.dto.SongDTO;
import cn.edu.seig.jokermusic.model.vo.SongDetailVO;
import cn.edu.seig.jokermusic.model.vo.SongVO;
import cn.edu.seig.jokermusic.result.PageResult;
import cn.edu.seig.jokermusic.result.Result;
import cn.edu.seig.jokermusic.service.ISongService;
import cn.edu.seig.jokermusic.service.LyricsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
@RestController
@RequestMapping("/song")
public class SongController {

    @Autowired
    private ISongService songService;
    @Autowired
    private LyricsService lyricsService;

    /**
     * 获取所有歌曲
     *
     * @param songDTO songDTO
     * @return 歌曲列表
     */
    @PostMapping("/getAllSongs")
    public Result<PageResult<SongVO>> getAllSongs(@RequestBody @Valid SongDTO songDTO, HttpServletRequest request) {
        return songService.getAllSongs(songDTO, request);
    }

    /**
     * 获取推荐歌曲
     * 推荐歌曲的数量为 20
     *
     * @param request 请求
     * @return 推荐歌曲列表
     */
    @GetMapping("/getRecommendedSongs")
    public Result<List<SongVO>> getRecommendedSongs(HttpServletRequest request) {
        return songService.getRecommendedSongs(request);
    }

    /**
     * 获取歌曲详情
     *
     * @param songId 歌曲id
     * @return 歌曲详情
     */
    @GetMapping("/getSongDetail/{id}")
    public Result<SongDetailVO> getSongDetail(@PathVariable("id") Long songId, HttpServletRequest request) {
        return songService.getSongDetail(songId, request);
    }

    /** 获取歌曲的本地歌词或按歌曲元数据匹配的同步歌词。 */
    @GetMapping("/getLyrics/{id}")
    public Result<String> getLyrics(@PathVariable("id") Long songId) {
        return lyricsService.getLyrics(songId);
    }

    /**
     * 获取需要登录才能使用的短时有效歌曲下载地址。
     *
     * @param songId 歌曲 ID
     * @return 预签名下载 URL
     */
    @GetMapping("/download/{id}")
    public Result<String> getDownloadUrl(@PathVariable("id") Long songId) {
        return songService.getDownloadUrl(songId);
    }


}
