package com.scenic.controller;

import com.scenic.entity.Message;
import com.scenic.entity.ScenicSpot;
import com.scenic.service.GuideInfoService;
import com.scenic.service.MessageService;
import com.scenic.service.ScenicSpotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Controller
public class ScenicController {

    // ==========================================
    // 服务注入
    // ==========================================
    @Autowired
    private ScenicSpotService scenicSpotService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private GuideInfoService guideInfoService;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/culture")
    public String culture() {
        return "culture";
    }

    @GetMapping("/guide")
    public String guide(Model model) {
        model.addAttribute("guideList", guideInfoService.getAll());
        return "guide";
    }

    @GetMapping("/message")
    public String message(Model model) {
        model.addAttribute("messageList", messageService.getAll());
        return "message";
    }

    @PostMapping("/message/submit")
    public String submitMessage(Message message) {
        messageService.add(message);
        return "redirect:/message";
    }

    @GetMapping("/scenic")
    public String getScenicList(Model model) {
        List<ScenicSpot> list = scenicSpotService.listAll();
        List<List<ScenicSpot>> groupList = new ArrayList<>();
        for (int i = 0; i < list.size(); i += 4) {
            int end = Math.min(i + 4, list.size());
            groupList.add(list.subList(i, end));
        }
        model.addAttribute("spotListList", groupList);
        return "scenic";
    }

    @GetMapping("/scenic/detail/{spotId}")
    public String getScenicDetail(@PathVariable String spotId, Model model) {
        ScenicSpot spot = scenicSpotService.getById(spotId);
        model.addAttribute("spot", spot);
        return "scenic_detail";
    }




}