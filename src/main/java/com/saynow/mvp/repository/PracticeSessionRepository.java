package com.saynow.mvp.repository;

import com.saynow.mvp.model.PracticeSession;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PracticeSessionRepository {

    private static final String SESSION_KEY = "practiceSession";

    public Optional<PracticeSession> find(HttpSession session) {
        return Optional.ofNullable((PracticeSession) session.getAttribute(SESSION_KEY));
    }

    public PracticeSession save(HttpSession session, PracticeSession practiceSession) {
        session.setAttribute(SESSION_KEY, practiceSession);
        return practiceSession;
    }
}
