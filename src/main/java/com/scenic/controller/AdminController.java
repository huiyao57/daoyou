package com.scenic.controller;

import com.scenic.entity.AdminUser;
import com.scenic.entity.DigitalHumanConfig;
import com.scenic.entity.InteractionLog;
import com.scenic.entity.KnowledgeBase;
import com.scenic.entity.Message;
import com.scenic.mapper.AdminUserMapper;
import com.scenic.service.DigitalHumanService;
import com.scenic.service.InteractionLogService;
import com.scenic.service.KnowledgeBaseService;
import com.scenic.service.MessageService;
import com.scenic.util.EmbeddingUtil;
import com.scenic.util.FileParserUtil;
import com.scenic.util.MilvusUtil;
import com.scenic.util.TextSplitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    @Autowired
    private AdminUserMapper adminUserMapper;

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private DigitalHumanService digitalHumanService;

    @Autowired
    private InteractionLogService interactionLogService;

    @Autowired
    private MessageService messageService;

    // ====================== 登录判断 ======================
    private boolean isLogin(HttpSession session) {
        return session.getAttribute("adminUser") != null;
    }

    // ====================== 登录页面 ======================
    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    // 登录提交接口
    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session) {
        AdminUser user = adminUserMapper.findByUsername(username);
        if (user != null && user.getPassword().equals(password)) {
            session.setAttribute("adminUser", username);
            return "redirect:/admin/dashboard";
        }
        return "redirect:/admin/login?error";
    }

    // ====================== 数据大屏 ======================
    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
        
        int todayCount = interactionLogService.getTodayCount();
        model.addAttribute("todayCount", todayCount);
        
        return "admin/dashboard";
    }

    // ====================== 知识库管理 ======================
    @GetMapping("/knowledge")
    public String knowledge(Model model, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        List<KnowledgeBase> list = knowledgeBaseService.listAll();
        model.addAttribute("list", list);
        return "admin/knowledge";
    }

    @PostMapping("/knowledge/save")
    public String saveKnowledge(KnowledgeBase knowledgeBase, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        try {
            // 如果是新增，设置默认值
            boolean isNew = knowledgeBase.getId() == null;
            if (isNew) {
                if (knowledgeBase.getType() == null || knowledgeBase.getType().isEmpty()) {
                    knowledgeBase.setType("FAQ");
                }
                knowledgeBase.setCreateTime(LocalDateTime.now());
            }
            knowledgeBaseService.save(knowledgeBase);

            // 同步向量到 Milvus
            if (knowledgeBase.getId() != null) {
                // 先清理旧向量（编辑时覆盖）
                MilvusUtil.deleteByKnowledgeId(knowledgeBase.getId().longValue());

                // 生成结构化标签片段
                String title = knowledgeBase.getTitle() != null ? knowledgeBase.getTitle() : "";
                String content = knowledgeBase.getContent() != null ? knowledgeBase.getContent() : "";
                List<String> chunks = buildStructuredChunks(title, content);

                // 生成向量并存入
                List<List<Float>> vectors = EmbeddingUtil.getEmbeddings(chunks);
                MilvusUtil.insertVectors(knowledgeBase.getId().longValue(), chunks, vectors);
                log.info("✅ 知识已同步到 Milvus, id={}, 片段数={}", knowledgeBase.getId(), chunks.size());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/knowledge?error";
        }
        return "redirect:/admin/knowledge";
    }

    @GetMapping("/knowledge/delete")
    public String deleteKnowledge(@RequestParam Integer id, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        knowledgeBaseService.delete(id);
        // 同步删除 Milvus 向量
        MilvusUtil.deleteByKnowledgeId(id.longValue());
        log.info("✅ 知识已删除，Milvus 向量已同步清理, id={}", id);
        return "redirect:/admin/knowledge";
    }

    @PostMapping("/knowledge/upload")
    public String uploadKnowledge(@RequestParam("file") MultipartFile file, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        try {
            log.info("📁 开始上传文件: {}, 大小: {} KB",
                    file.getOriginalFilename(), file.getSize() / 1024);

            // 1. 解析文件
            String content = FileParserUtil.parse(file);
            log.info("✅ 文件解析成功，内容长度: {} 字符", content.length());

            // 2. 切割文本
            List<String> rawChunks = TextSplitter.split(content, 800);
            log.info("✂️ 文本切割完成，共 {} 个片段", rawChunks.size());

            // 给每个片段加上文件名前缀
            String filename = file.getOriginalFilename();
            String filePrefix = "【" + (filename != null ? filename.replaceAll("\\.\\w+$","") : "未命名文件") + "】";
            List<String> chunks = new ArrayList<>();
            for (String c : rawChunks) {
                chunks.add(filePrefix + c);
            }

            // 3. 先保存到 MySQL，获取知识库 ID
            KnowledgeBase kb = new KnowledgeBase();
            kb.setType("FILE");
            kb.setTitle(filename != null ? filename : "未命名文件");
            kb.setContent(content.length() > 1000 ? content.substring(0, 1000) + "..." : content);
            kb.setCreateTime(LocalDateTime.now());
            knowledgeBaseService.save(kb);
            Long knowledgeId = kb.getId().longValue();
            log.info("✅ 文件记录已保存到数据库, id={}", knowledgeId);

            // 4. 生成向量
            log.info("🔄 开始生成向量...");
            List<List<Float>> vectors = EmbeddingUtil.getEmbeddings(chunks);
            log.info("✅ 向量生成成功，共 {} 个向量，每个维度: {}",
                    vectors.size(), vectors.isEmpty() ? 0 : vectors.get(0).size());

            // 5. 存储到 Milvus（关联 knowledgeId）
            log.info(" 开始存入 Milvus...");
            MilvusUtil.insertVectors(knowledgeId, chunks, vectors);
            log.info("✅ 向量数据已成功存入 Milvus！");

            return "redirect:/admin/knowledge?success=upload";
        } catch (Exception e) {
            log.error("❌ 上传知识库失败", e);
            e.printStackTrace();
            return "redirect:/admin/knowledge?error=upload";
        }
    }

    // ====================== 数字人配置 ======================
    @GetMapping("/avatar")
    public String avatar(Model model, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
        model.addAttribute("config", digitalHumanService.getActiveConfig());
        return "admin/avatar";
    }

    @PostMapping("/avatar/save")
    @ResponseBody
    public Map<String, Object> saveAvatarConfig(@RequestParam(required = false) Integer id,
                                                 @RequestParam String avatarUrl,
                                                 @RequestParam(required = false) String imageUrl,
                                                 @RequestParam String clothingStyle,
                                                 @RequestParam String voiceType,
                                                 @RequestParam String sceneStyle,
                                                 @RequestParam(required = false) Integer isActive,
                                                 HttpSession session) {
        if (!isLogin(session)) {
            return Map.of("code", 401, "msg", "未登录");
        }

        try {
            DigitalHumanConfig config = new DigitalHumanConfig();
            config.setId(id);
            config.setAvatarUrl(avatarUrl);
            if (imageUrl != null) config.setImageUrl(imageUrl);
            config.setClothingStyle(clothingStyle);
            config.setVoiceType(voiceType);
            config.setSceneStyle(sceneStyle);
            config.setIsActive(isActive != null ? isActive : 0);

            digitalHumanService.saveConfig(config);
            return Map.of("code", 200, "msg", "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of("code", 500, "msg", "保存失败: " + e.getMessage());
        }
    }

    @PostMapping("/avatar/upload-image")
    @ResponseBody
    public Map<String, Object> uploadAvatarImage(@RequestParam("file") MultipartFile file) {
        try {
            String originalName = file.getOriginalFilename();
            String ext = originalName != null ? originalName.substring(originalName.lastIndexOf('.')) : ".png";
            String fileName = UUID.randomUUID().toString() + ext;

            // 使用绝对路径保存到项目根目录下的 uploads 文件夹
            String userDir = System.getProperty("user.dir");
            Path uploadDir = Paths.get(userDir, "uploads", "digital-human", "characters");
            if (!Files.exists(uploadDir)) Files.createDirectories(uploadDir);

            Path targetFile = uploadDir.resolve(fileName);
            file.transferTo(targetFile.toFile());

            String imageUrl = "/uploads/digital-human/characters/" + fileName;
            log.info("✅ 数字人形象图片上传成功: {}", imageUrl);
            return Map.of("code", 200, "imageUrl", imageUrl);
        } catch (Exception e) {
            log.error("❌ 上传失败", e);
            return Map.of("code", 500, "msg", "上传失败: " + e.getMessage());
        }
    }

    // ====================== 游客报告 ======================
    @GetMapping("/report")
    public String report(Model model, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        Map<String, Object> report = interactionLogService.buildReport();
        List<InteractionLog> logList = interactionLogService.getAllLog();
        List<Message> messageList = messageService.getAll();

        model.addAttribute("report", report);
        model.addAttribute("logList", logList);
        model.addAttribute("messageList", messageList);
        return "admin/report";
    }

    @GetMapping("/message/delete")
    public String deleteMessage(@RequestParam Integer id, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
        messageService.delete(id);
        return "redirect:/admin/report";
    }

    // ====================== 退出登录 ======================
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("adminUser");
        return "redirect:/admin/login";
    }

    // ====================== 调试接口 ======================
    @GetMapping("/debug/milvus-stats")
    @ResponseBody
    public Map<String, Object> getMilvusStats(HttpSession session) {
        if (!isLogin(session)) {
            return Map.of("code", 401, "msg", "未登录");
        }
        
        try {
            long rowCount = MilvusUtil.getRowCount();
            return Map.of(
                "code", 200,
                "collectionName", "knowledge_vector",
                "rowCount", rowCount,
                "status", rowCount > 0 ? "有数据" : "无数据"
            );
        } catch (Exception e) {
            log.error("获取 Milvus 统计失败", e);
            return Map.of(
                "code", 500,
                "msg", "获取失败: " + e.getMessage()
            );
        }
    }

    /**
     * 将知识内容按结构化标签拆分成多个片段
     * 例如: 【灵山大照壁-位置】具体位置：景区入口处...
     */
    private List<String> buildStructuredChunks(String title, String content) {
        List<String> chunks = new ArrayList<>();

        // 先提取景点名称（title 中可能包含）
        String spotName = title;
        if (content.startsWith("问题：") || content.startsWith("景点")) {
            // 尝试从 content 中提取景点名称
            for (String line : content.split("\n")) {
                if (line.contains("景点名称")) {
                    spotName = line.replaceAll(".*景点名称[：:]\\s*", "").trim();
                    break;
                }
            }
        }

        // 按已知标签拆分
        String[] labels = {"景区名称", "景点ID", "景点名称", "具体位置", "建筑/景观参数",
                          "核心功能", "文化内涵", "详细介绍", "游玩亮点", "演艺/开放信息", "备注"};

        for (String label : labels) {
            // 查找标签在 content 中的位置
            int start = -1, end = -1;
            for (String line : content.split("\n")) {
                line = line.trim();
                if (line.contains(label + "：") || line.contains(label + ":")) {
                    // 找到这个标签行
                    String value = line.replaceAll(".*" + label + "[：:]\\s*", "").trim();
                    if (!value.isEmpty()) {
                        chunks.add("【" + spotName + "-" + label + "】" + value);
                    }
                }
            }
        }

        // 如果没有匹配到任何标签，整段作为一条
        if (chunks.isEmpty()) {
            chunks.add("【" + spotName + "】" + content);
        }

        return chunks;
    }

}