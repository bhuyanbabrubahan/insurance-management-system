package com.ims.notification.service;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.ims.claim.entity.Claim;
import com.ims.notification.enums.NotificationEventType;
import com.ims.payment.entity.Payment;
import com.ims.policy.entity.Policy;

@Component
public class NotificationMessageFactory {

    public record NotificationMessage(
        NotificationEventType eventType,
        String subject,
        String body
    ) {}

    public NotificationMessage policyIssued(Policy policy) {

        return new NotificationMessage(
            NotificationEventType.POLICY_ISSUED,
            "Your insurance policy has been issued",
            """
            Dear %s,

            Your insurance policy has been successfully issued.

            Policy Number: %s
            Sum Insured: %s
            Premium: %s
            Start Date: %s
            End Date: %s

            Thank you for choosing our insurance service.

            Regards,
            Insurance Management System
            """.formatted(
                policy.getCustomer().getFullName(),
                policy.getPolicyNumber(),
                policy.getSumInsured(),
                policy.getTotalPremium(),
                policy.getPolicyStartDate(),
                policy.getPolicyEndDate()
            )
        );
    }

    public NotificationMessage paymentSuccess(Payment payment) {

        return new NotificationMessage(
            NotificationEventType.PAYMENT_SUCCESS,
            "Payment successful",
            """
            Dear %s,

            Your insurance payment has been received successfully.

            Payment Reference: %s
            Policy Number: %s
            Amount: %s
            Payment Date: %s
            Receipt Number: %s

            Your policy is now active.

            Regards,
            Insurance Management System
            """.formatted(
                payment.getPolicy().getCustomer().getFullName(),
                payment.getPaymentReference(),
                payment.getPolicy().getPolicyNumber(),
                payment.getAmount(),
                payment.getPaidAt(),
                payment.getReceiptNumber()
            )
        );
    }

    public NotificationMessage paymentFailed(Payment payment) {

        return new NotificationMessage(
            NotificationEventType.PAYMENT_FAILED,
            "Payment unsuccessful",
            """
            Dear %s,

            Your insurance payment could not be completed.

            Payment Reference: %s
            Policy Number: %s
            Amount: %s
            Reason: %s

            Please contact your insurer or initiate a new payment.

            Regards,
            Insurance Management System
            """.formatted(
                payment.getPolicy().getCustomer().getFullName(),
                payment.getPaymentReference(),
                payment.getPolicy().getPolicyNumber(),
                payment.getAmount(),
                payment.getFailureReason()
            )
        );
    }

    public NotificationMessage claimSubmitted(Claim claim) {

        return new NotificationMessage(
            NotificationEventType.CLAIM_SUBMITTED,
            "Your insurance claim has been submitted",
            """
            Dear %s,

            Your insurance claim has been successfully registered.

            Claim Number: %s
            Policy Number: %s
            Claim Type: %s
            Claimed Amount: %s
            Incident Date: %s

            You will receive further updates about your claim.

            Regards,
            Insurance Management System
            """.formatted(
                claim.getPolicy().getCustomer().getFullName(),
                claim.getClaimNumber(),
                claim.getPolicy().getPolicyNumber(),
                claim.getClaimType(),
                claim.getClaimedAmount(),
                claim.getIncidentDate()
            )
        );
    }

    public NotificationMessage claimDecision(Claim claim) {

        boolean approved =
            claim.getStatus().name().equals("APPROVED");

        NotificationEventType eventType = approved
            ? NotificationEventType.CLAIM_APPROVED
            : NotificationEventType.CLAIM_REJECTED;

        String subject = approved
            ? "Your insurance claim has been approved"
            : "Your insurance claim has been rejected";

        String body = """
            Dear %s,

            Your insurance claim has been reviewed.

            Claim Number: %s
            Policy Number: %s
            Decision: %s
            Claimed Amount: %s
            Approved Amount: %s
            Remarks: %s

            Regards,
            Insurance Management System
            """.formatted(
                claim.getPolicy().getCustomer().getFullName(),
                claim.getClaimNumber(),
                claim.getPolicy().getPolicyNumber(),
                claim.getStatus(),
                claim.getClaimedAmount(),
                claim.getApprovedAmount() == null
                    ? "N/A"
                    : claim.getApprovedAmount(),
                claim.getReviewRemarks() == null
                    ? "N/A"
                    : claim.getReviewRemarks()
            );

        return new NotificationMessage(eventType, subject, body);
    }

    public NotificationMessage claimSettled(Claim claim) {

        return new NotificationMessage(
            NotificationEventType.CLAIM_SETTLED,
            "Your insurance claim has been settled",
            """
            Dear %s,

            Your approved insurance claim has been settled.

            Claim Number: %s
            Policy Number: %s
            Settlement Reference: %s
            Settled Amount: %s
            Settlement Date: %s

            Thank you.

            Regards,
            Insurance Management System
            """.formatted(
                claim.getPolicy().getCustomer().getFullName(),
                claim.getClaimNumber(),
                claim.getPolicy().getPolicyNumber(),
                claim.getSettlementReference(),
                claim.getApprovedAmount(),
                claim.getSettledAt()
            )
        );
    }
}