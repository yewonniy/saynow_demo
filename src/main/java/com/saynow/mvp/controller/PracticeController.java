package com.saynow.mvp.controller;

import com.saynow.mvp.dto.ResponseForm;
import com.saynow.mvp.model.PracticeSession;
import com.saynow.mvp.model.ResponseMode;
import com.saynow.mvp.service.PracticeService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping
public class PracticeController {

    private final PracticeService practiceService;

    public PracticeController(PracticeService practiceService) {
        this.practiceService = practiceService;
    }

    @GetMapping("/")
    public String home(HttpSession session) {
        practiceService.reset(session);
        return "intro-1";
    }

    @GetMapping("/intro")
    public String intro() {
        return "intro-2";
    }

    @GetMapping("/practice")
    public String practice(Model model, HttpSession session) {
        PracticeSession practiceSession = practiceService.initializeSession(session);
        model.addAttribute("view", practiceService.buildPracticeView(practiceSession));
        model.addAttribute("responseForm", new ResponseForm("", ResponseMode.VOICE));
        return "practice";
    }

    @PostMapping("/practice/start")
    public String start(HttpSession session) {
        PracticeSession practiceSession = practiceService.initializeSession(session);
        practiceService.startPrompt(practiceSession);
        return "redirect:/practice";
    }

    @PostMapping("/practice/respond")
    public String respond(@Valid @ModelAttribute("responseForm") ResponseForm responseForm,
                          BindingResult bindingResult,
                          HttpSession session,
                          Model model) {
        PracticeSession practiceSession = practiceService.initializeSession(session);
        if (bindingResult.hasErrors()) {
            model.addAttribute("view", practiceService.buildPracticeView(practiceSession));
            return "practice";
        }

        practiceService.submitResponse(practiceSession, responseForm.transcript(), responseForm.mode());
        return "redirect:/practice";
    }

    @PostMapping("/practice/freeze")
    public String freeze(HttpSession session) {
        PracticeSession practiceSession = practiceService.initializeSession(session);
        practiceService.markFreeze(practiceSession);
        return "redirect:/practice";
    }

    @PostMapping("/practice/retry")
    public String retry(HttpSession session) {
        PracticeSession practiceSession = practiceService.initializeSession(session);
        practiceService.retryCurrentPrompt(practiceSession);
        return "redirect:/practice";
    }

    @PostMapping("/practice/reset")
    public String reset(HttpSession session, RedirectAttributes redirectAttributes) {
        practiceService.reset(session);
        redirectAttributes.addFlashAttribute("restartMessage", "새 문장으로 다시 시작했어요.");
        return "redirect:/practice";
    }
}
