package com.scenic.controller;

import com.scenic.entity.KnowledgeBase;
import com.scenic.entity.AdminUser;
import com.scenic.mapper.AdminUserMapper;
import com.scenic.service.KnowledgeBaseService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import com.scenic.util.FileParserUtil;
import com.scenic.util.TextSplitter;
import com.scenic.util.DoubaoEmbeddingUtil;
import com.scenic.util.MilvusUtil;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private AdminUserMapper adminUserMapper;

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
    public String dashboard(HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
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
            if (knowledgeBase.getId() == null) {
                if (knowledgeBase.getType() == null || knowledgeBase.getType().isEmpty()) {
                    knowledgeBase.setType("FAQ");
                }
            }
            knowledgeBaseService.save(knowledgeBase);
        } catch (Exception e) {
            // 打印错误信息，方便调试
            e.printStackTrace();
            // 可以添加错误提示到 session 或 model
            return "redirect:/admin/knowledge?error";
        }
        return "redirect:/admin/knowledge";
    }

    @GetMapping("/knowledge/delete")
    public String deleteKnowledge(@RequestParam Integer id, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        knowledgeBaseService.delete(id);
        return "redirect:/admin/knowledge";
    }

    @PostMapping("/knowledge/upload")
    public String uploadKnowledge(@RequestParam("file") MultipartFile file, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";

        try {
            // 1. 解析文件
            String content = FileParserUtil.parse(file);
            
            // 2. 切割文本（每段最多 800 字）
            List<String> chunks = TextSplitter.split(content, 800);
            
            // 3. 生成向量
            List<List<Double>> vectors = DoubaoEmbeddingUtil.getEmbeddings(chunks);
            
            // 4. 存储到 Milvus
            MilvusUtil.insertVectors(chunks, vectors);
            
            return "redirect:/admin/knowledge?success=upload";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/knowledge?error=upload";
        }
    }

    // ====================== 数字人配置 ======================
    @GetMapping("/avatar")
    public String avatar(HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
        return "admin/avatar";
    }

    // ====================== 游客报告 ======================
    @GetMapping("/report")
    public String report(Model model, HttpSession session) {
        if (!isLogin(session)) return "redirect:/admin/login";
        return "admin/report";
    }

    // ====================== 退出登录 ======================
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("adminUser");
        return "redirect:/admin/login";
    }
}