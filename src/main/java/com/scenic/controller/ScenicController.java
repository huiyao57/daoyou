package com.scenic.controller;

import com.scenic.entity.GuideInfo;
import com.scenic.entity.Message;
import com.scenic.service.GuideInfoService;
import com.scenic.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/")
public class ScenicController {

    @Autowired
    private GuideInfoService guideInfoService;

    @Autowired
    private MessageService messageService;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/culture")
    public String culture() {
        return "culture";
    }

    @GetMapping("/scenic")
    public String scenic() {
        return "scenic";
    }

    @GetMapping("/guide")
    public String guide(Model model) {
        List<GuideInfo> guideList = guideInfoService.getAll();
        model.addAttribute("guideList", guideList);
        return "guide";
    }

    @GetMapping("/message")
    public String message(Model model) {
        List<Message> messageList = messageService.getAll();
        model.addAttribute("messageList", messageList);
        return "message";
    }

    @PostMapping("/message/submit")
    public String submitMessage(@RequestParam String username,
                                @RequestParam(required = false) String phone,
                                @RequestParam String content) {
        Message message = new Message();
        message.setUsername(username);
        message.setPhone(phone);
        message.setContent(content);
        message.setCreateTime(LocalDateTime.now());
        
        messageService.add(message);
        
        return "redirect:/message";
    }

}