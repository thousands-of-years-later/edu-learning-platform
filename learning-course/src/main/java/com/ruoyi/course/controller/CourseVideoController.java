package com.ruoyi.course.controller;

import java.util.List;
import java.util.Map;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.CourseChapter;
import com.ruoyi.course.domain.CourseVideo;
import com.ruoyi.course.service.ICourseChapterService;
import com.ruoyi.course.service.ICourseVideoService;
import com.ruoyi.course.utils.VideoDurationUtils;

/**
 * 课程视频 控制器
 *
 * 视频是课程的从属内容，不单开权限：读用 course:course:view，
 * 写复用 course:course:add / edit / remove，同样是管理员专属。
 *
 * @author edu
 */
@Controller
@RequestMapping("/course/video")
public class CourseVideoController extends BaseController
{
    /** 页面根路径，模板位于 templates/<prefix>/ 下 */
    private String prefix = "course/video";

    /** 非管理员尝试写操作时的统一提示 */
    private static final String ADMIN_ONLY_MSG = "只有超级管理员可以维护课程数据";

    @Autowired
    private ICourseVideoService courseVideoService;

    @Autowired
    private ICourseChapterService courseChapterService;

    @Autowired
    private com.ruoyi.course.service.ICourseService courseService;

    private boolean canWriteCourse(Long courseId)
    {
        return ShiroUtils.isAdmin() || courseService.isCourseAuthor(courseId, ShiroUtils.getUserId());
    }

    private boolean canWriteVideo(Long videoId)
    {
        CourseVideo video = courseVideoService.selectVideoById(videoId);
        return video != null && canWriteCourse(video.getCourseId());
    }

    /**
     * 视频归属于某个课程，courseId 缺失时直接回到课程列表，
     * 否则查询条件为空会把全库视频都列出来。
     */
    @RequiresPermissions("course:course:view")
    @GetMapping()
    public String video(Long courseId, ModelMap mmap)
    {
        if (StringUtils.isNull(courseId))
        {
            return "redirect:/course/course";
        }
        mmap.put("courseId", courseId);
        return prefix + "/video";
    }

    /**
     * courseId 走路径变量：RuoYi 的 $.operate.add(id) 只会替换 createUrl 里的 {id} 占位符，
     * 带不了 query string（见 system/dict/data 的同款写法）。
     */
    @RequiresPermissions("course:course:add")
    @GetMapping("/add/{courseId}")
    public String add(@PathVariable("courseId") Long courseId,
                      @RequestParam(value = "chapterId", required = false) Long chapterId,
                      ModelMap mmap)
    {
        if (!canWriteCourse(courseId))
        {
            return "redirect:/course/course";
        }
        mmap.put("courseId", courseId);
        mmap.put("chapters", selectChapters(courseId));
        // 从课程目录的某个章节点「新增小节」时带上 chapterId，页面会默认选中该章节
        mmap.put("chapterId", chapterId);
        return prefix + "/add";
    }

    @RequiresPermissions("course:course:edit")
    @GetMapping("/edit/{videoId}")
    public String edit(@PathVariable("videoId") Long videoId, ModelMap mmap)
    {
        CourseVideo video = courseVideoService.selectVideoById(videoId);
        if (video == null || !canWriteCourse(video.getCourseId()))
        {
            return "redirect:/course/course";
        }
        mmap.put("video", video);
        mmap.put("chapters", StringUtils.isNull(video) ? null : selectChapters(video.getCourseId()));
        return prefix + "/edit";
    }

    /**
     * 按约定不加权限注解：视频列表对普通用户开放
     */
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(CourseVideo video)
    {
        startPage();
        List<CourseVideo> list = courseVideoService.selectVideoList(video);
        return getDataTable(list);
    }

    @RequiresPermissions("course:course:remove")
    @Log(title = "课程视频", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        Long[] videoIds = com.ruoyi.common.core.text.Convert.toLongArray(ids);
        java.util.Set<Long> courseIds = new java.util.LinkedHashSet<>();
        if (videoIds != null)
        {
            for (Long videoId : videoIds)
            {
                if (!canWriteVideo(videoId))
                {
                    return error("无权操作该课程视频");
                }
                CourseVideo video = courseVideoService.selectVideoById(videoId);
                if (video != null)
                {
                    courseIds.add(video.getCourseId());
                }
            }
        }
        int rows = courseVideoService.deleteVideoByIds(ids);
        if (rows > 0)
        {
            for (Long courseId : courseIds)
            {
                courseService.markPending(courseId);
            }
        }
        return toAjax(rows);
    }

    @RequiresPermissions("course:course:add")
    @Log(title = "课程视频", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@Validated CourseVideo video)
    {
        if (!canWriteCourse(video.getCourseId()))
        {
            return error("无权操作该课程");
        }
        video.setCreateBy(getLoginName());
        // 保存时一律按实际视频重算：运营手填的时长（例如 6 分钟填成 10 分钟）不能进库
        Integer detected = VideoDurationUtils.fromUrl(video.getVideoUrl());
        if (detected != null)
        {
            video.setDuration(detected);
        }
        int rows = courseVideoService.insertVideo(video);
        if (rows > 0)
        {
            courseService.markPending(video.getCourseId());
        }
        return toAjax(rows);
    }

    @RequiresPermissions("course:course:edit")
    @Log(title = "课程视频", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@Validated CourseVideo video)
    {
        if (!canWriteVideo(video.getVideoId()))
        {
            return error("无权操作该课程视频");
        }
        video.setUpdateBy(getLoginName());
        // 编辑时重新探测一次：修复历史手工填写错误（例如 6 分钟视频写成 10 分钟）
        Integer detected = VideoDurationUtils.fromUrl(video.getVideoUrl());
        if (detected != null)
        {
            video.setDuration(detected);
        }
        CourseVideo old = courseVideoService.selectVideoById(video.getVideoId());
        int rows = courseVideoService.updateVideo(video);
        if (rows > 0 && old != null)
        {
            courseService.markPending(old.getCourseId());
        }
        return toAjax(rows);
    }

    /**
     * 分批刷新视频时长：读取 MP4 真实时长，修复历史手工填写错误。
     * 前端按 nextOffset 循环调用，避免一次全量请求被网关超时截断。
     */
    @RequiresPermissions("course:course:edit")
    @Log(title = "课程视频", businessType = BusinessType.UPDATE)
    @PostMapping("/refreshDuration")
    @ResponseBody
    public AjaxResult refreshDuration(Integer offset, Integer batch)
    {
        if (!ShiroUtils.isAdmin())
        {
            return error(ADMIN_ONLY_MSG);
        }
        Map<String, Object> result = courseVideoService.refreshDurations(getLoginName(),
                offset == null ? 0 : offset,
                batch == null ? 20 : Math.min(Math.max(batch, 1), 50));
        AjaxResult ajax = AjaxResult.success();
        ajax.putAll(result);
        return ajax;
    }

    /**
     * 视频表单的章节下拉：只列当前课程下的章节（可选，不选就是「无章节」）
     */
    private List<CourseChapter> selectChapters(Long courseId)
    {
        if (StringUtils.isNull(courseId))
        {
            return null;
        }
        CourseChapter chapter = new CourseChapter();
        chapter.setCourseId(courseId);
        return courseChapterService.selectChapterList(chapter);
    }
}
