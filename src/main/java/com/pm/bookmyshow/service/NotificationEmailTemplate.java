package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Enum.NotificationType;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NotificationEmailTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([A-Z_]+)\\}\\}");

    private static final String HTML_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="margin:0;padding:0;background-color:#f3f4f6;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#111827;">
              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background-color:#f3f4f6;padding:32px 16px;">
                <tr>
                  <td align="center">
                    <table role="presentation" width="600" cellpadding="0" cellspacing="0" style="width:100%;max-width:600px;background-color:#ffffff;border-radius:14px;overflow:hidden;border:1px solid #e5e7eb;">
                      <tr>
                        <td style="background-color:#111827;padding:22px 32px;">
                          <span style="font-size:20px;font-weight:700;color:#ffffff;letter-spacing:-0.3px;">Book<span style="color:#ff3b6b;">My</span>Show</span>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:32px 32px 8px 32px;">
                          <span style="display:inline-block;padding:5px 12px;border-radius:999px;font-size:11px;font-weight:700;letter-spacing:0.9px;text-transform:uppercase;background-color:{{BADGE_BG}};color:{{BADGE_FG}};">{{BADGE}}</span>
                          <h1 style="margin:18px 0 10px 0;font-size:24px;line-height:1.3;font-weight:700;color:#111827;">{{HEADLINE}}</h1>
                          <p style="margin:0;font-size:15px;line-height:1.65;color:#4b5563;">{{MESSAGE}}</p>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:24px 32px 8px 32px;">
                          <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="border:1px solid #e5e7eb;border-radius:10px;border-collapse:separate;">
                            <tr>
                              <td style="padding:14px 18px;font-size:12px;font-weight:600;color:#6b7280;text-transform:uppercase;letter-spacing:0.6px;width:150px;border-bottom:1px solid #f3f4f6;">Event</td>
                              <td style="padding:14px 18px;font-size:15px;font-weight:600;color:#111827;border-bottom:1px solid #f3f4f6;">{{EVENT}}</td>
                            </tr>
                            <tr>
                              <td style="padding:14px 18px;font-size:12px;font-weight:600;color:#6b7280;text-transform:uppercase;letter-spacing:0.6px;border-bottom:1px solid #f3f4f6;">Registration</td>
                              <td style="padding:14px 18px;font-size:15px;font-weight:600;color:#111827;border-bottom:1px solid #f3f4f6;">{{REGISTRATION}}</td>
                            </tr>
                            <tr>
                              <td style="padding:14px 18px;font-size:12px;font-weight:600;color:#6b7280;text-transform:uppercase;letter-spacing:0.6px;">Status</td>
                              <td style="padding:14px 18px;font-size:15px;font-weight:700;color:{{BADGE_FG}};">{{STATUS}}</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:20px 32px 30px 32px;">
                          <p style="margin:0;font-size:13px;line-height:1.65;color:#6b7280;">{{SUPPORTING}}</p>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:18px 32px;background-color:#f9fafb;border-top:1px solid #eef0f2;">
                          <p style="margin:0;font-size:12px;line-height:1.6;color:#9ca3af;">This is an automated message from BookMyShow for {{RECIPIENT}}. Please do not reply to this email.</p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """;

    public RenderedEmail render(NotificationEventDTO event) {
        if (event == null || event.getPayload() == null) {
            throw new IllegalArgumentException("Notification payload is required");
        }

        NotificationEventDTO.NotificationPayload payload = event.getPayload();
        String recipient = payload.recipientEmail() == null ? "" : payload.recipientEmail().trim();
        if (recipient.isEmpty()) {
            throw new IllegalArgumentException("Notification recipient email is required");
        }

        Style style = styleFor(event.getNotificationType());
        String rawEventName = payload.eventName() == null ? "" : payload.eventName().trim();
        String eventName = rawEventName.isEmpty() ? "your event" : rawEventName;
        String subject = rawEventName.isEmpty()
                ? style.subject()
                : style.subject() + " \u2014 " + rawEventName;

        String rawMessage = payload.message() == null ? "" : payload.message().trim();
        String message = rawMessage.isEmpty() ? style.headline() : rawMessage;
        String registration = payload.registrationId() == null ? "\u2014" : "#" + payload.registrationId();

        Map<String, String> values = Map.of(
                "BADGE_BG", style.badgeBackground(),
                "BADGE_FG", style.accent(),
                "BADGE", escapeHtml(style.badge()),
                "HEADLINE", escapeHtml(style.headline()),
                "MESSAGE", escapeHtml(message),
                "EVENT", escapeHtml(eventName),
                "REGISTRATION", escapeHtml(registration),
                "STATUS", escapeHtml(style.badge()),
                "SUPPORTING", escapeHtml(style.supporting()),
                "RECIPIENT", escapeHtml(recipient)
        );
        String html = PLACEHOLDER.matcher(HTML_TEMPLATE).replaceAll(match ->
                Matcher.quoteReplacement(values.getOrDefault(match.group(1), match.group(0)))
        );

        String text = """
                BOOKMYSHOW

                %s

                Event:        %s
                Registration: %s
                Status:       %s

                %s

                %s

                This is an automated message from BookMyShow for %s. Please do not reply to this email.
                """.formatted(
                style.headline(),
                eventName,
                registration,
                style.badge(),
                message,
                style.supporting(),
                recipient
        );

        return new RenderedEmail(subject, text, html);
    }

    private Style styleFor(NotificationType type) {
        if (type == NotificationType.REGISTRATION_CANCELLED) {
            return new Style(
                    "Your booking has been cancelled",
                    "Your booking has been cancelled",
                    "Your seats have been released. You can make a new booking whenever you are ready.",
                    "Cancelled",
                    "#fdecec",
                    "#b91c1c"
            );
        }
        if (type == NotificationType.REGISTRATION_EXPIRED) {
            return new Style(
                    "Your booking hold has expired",
                    "Your booking hold has expired",
                    "The payment window closed before the booking was confirmed and your seats were released. Please book again to continue.",
                    "Expired",
                    "#fff4e5",
                    "#b45309"
            );
        }
        return new Style(
                "Your booking is confirmed",
                "Your booking is confirmed",
                "Your payment was successful and your seat is locked in. Please keep this email for your records.",
                "Confirmed",
                "#e8f7ee",
                "#15803d"
        );
    }

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private record Style(
            String subject,
            String headline,
            String supporting,
            String badge,
            String badgeBackground,
            String accent
    ) {
    }

    public record RenderedEmail(String subject, String text, String html) {
    }
}
