package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.ReportEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.DonationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.ReportJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.model.enums.ReportReason;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportService {

    private final ReportJpaRepository reportRepository;
    private final UserJpaRepository userRepository;
    private final DonationJpaRepository donationRepository;

    public ReportService(
            ReportJpaRepository reportRepository,
            UserJpaRepository userRepository,
            DonationJpaRepository donationRepository
    ) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.donationRepository = donationRepository;
    }

    @Transactional
    public void reportUser(String reporterEmail, Long reportedUserId, ReportReason reason,
                           String details, Long donationId) {
        if (reason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le motif du signalement est obligatoire.");
        }

        UserEntity reporter = userRepository.findByEmail(reporterEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));

        if (reporter.getId().equals(reportedUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas vous signaler vous-même.");
        }

        UserEntity reportedUser = userRepository.findById(reportedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur signalé introuvable."));

        DonationEntity donation = null;
        if (donationId != null) {
            donation = donationRepository.findById(donationId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Don introuvable."));
        }

        ReportEntity report = new ReportEntity();
        report.setReporter(reporter);
        report.setReportedUser(reportedUser);
        report.setDonation(donation);
        report.setReason(reason);
        report.setDetails(details != null ? details.trim() : null);
        report.setStatus("OPEN");

        reportRepository.save(report);
    }
}

