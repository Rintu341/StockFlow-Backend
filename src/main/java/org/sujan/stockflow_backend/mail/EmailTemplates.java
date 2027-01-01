package org.sujan.stockflow_backend.mail;

import org.springframework.web.util.HtmlUtils;

/**
 * Every email the app sends. Anything typed by a person (names, business name) is
 * HTML-escaped before it goes into the HTML part, so nobody can inject markup.
 */
public final class EmailTemplates {

    private EmailTemplates() {
    }

    public static EmailMessage test(String to) {
        String text = "This is a test email from StockFlow. If you can read this, email sending works.";
        String html = wrap("Test email",
                "<p style=\"font-size:15px;line-height:22px;\">If you can read this, email sending works.</p>");
        return new EmailMessage(to, "StockFlow test email", text, html);
    }

    public static EmailMessage invite(String to, String inviteeName, String inviterName,
                                      String businessName, String roleLabel,
                                      String code, int validHours) {
        String shown = displayCode(code);

        String text = String.join("\n",
                "Hi " + inviteeName + ",",
                "",
                inviterName + " added you to " + businessName + " on StockFlow as " + roleLabel + ".",
                "",
                "Your invite code: " + shown,
                "",
                "To get started:",
                "1. Open the StockFlow app.",
                "2. On the login screen, tap \"Have an invite code?\".",
                "3. Enter this email address (" + to + "), the code above, and choose your own password.",
                "",
                "The code works for " + validHours + " hours and can be used once.",
                "",
                "If you did not expect this invitation, you can ignore this email.");

        String body = "<p style=\"font-size:15px;line-height:22px;\">Hi " + esc(inviteeName) + ",</p>"
                + "<p style=\"font-size:15px;line-height:22px;\">" + esc(inviterName)
                + " added you to <b>" + esc(businessName) + "</b> on StockFlow as <b>"
                + esc(roleLabel) + "</b>.</p>"
                + "<p style=\"font-size:15px;margin-bottom:0;\">Your invite code:</p>"
                + codeBox(shown)
                + "<ol style=\"font-size:15px;line-height:24px;padding-left:20px;\">"
                + "<li>Open the StockFlow app.</li>"
                + "<li>On the login screen, tap <b>Have an invite code?</b></li>"
                + "<li>Enter this email address, the code above, and choose your own password.</li>"
                + "</ol>"
                + "<p style=\"font-size:13px;color:#6b7280;\">The code works for " + validHours
                + " hours and can be used once.</p>";

        return new EmailMessage(to,
                inviterName + " invited you to " + businessName + " on StockFlow",
                text, wrap("You are invited to " + esc(businessName), body));
    }

    public static EmailMessage resetCode(String to, String name, String code, int validMinutes) {
        String text = String.join("\n",
                "Hi " + name + ",",
                "",
                "Your StockFlow password reset code is: " + code,
                "",
                "Enter it in the app together with your new password. The code works for "
                        + validMinutes + " minutes and can be used once.",
                "",
                "If you did not ask to reset your password, you can ignore this email. "
                        + "Your password has not been changed.");

        String body = "<p style=\"font-size:15px;line-height:22px;\">Hi " + esc(name) + ",</p>"
                + "<p style=\"font-size:15px;margin-bottom:0;\">Your password reset code:</p>"
                + codeBox(code)
                + "<p style=\"font-size:15px;line-height:22px;\">Enter it in the app together with your new password.</p>"
                + "<p style=\"font-size:13px;color:#6b7280;\">The code works for " + validMinutes
                + " minutes and can be used once. If you did not ask for this, ignore this email: "
                + "your password has not been changed.</p>";

        return new EmailMessage(to, "Your StockFlow password reset code", text,
                wrap("Reset your password", body));
    }

    /** Sent when someone who has not finished setting up asks for a password reset. */
    public static EmailMessage accountNotSetUp(String to, String name) {
        String text = String.join("\n",
                "Hi " + name + ",",
                "",
                "Someone asked to reset the password for this StockFlow account, but the account "
                        + "has not been set up yet, so there is no password to reset.",
                "",
                "Use the invite code from your invitation email to choose your password "
                        + "(login screen, \"Have an invite code?\"). If that email is gone or the "
                        + "code has expired, ask your Admin to send a new invitation.",
                "",
                "If this was not you, you can ignore this email.");

        String body = "<p style=\"font-size:15px;line-height:22px;\">Hi " + esc(name) + ",</p>"
                + "<p style=\"font-size:15px;line-height:22px;\">Someone asked to reset the password for "
                + "this StockFlow account, but the account has not been set up yet, so there is no "
                + "password to reset.</p>"
                + "<p style=\"font-size:15px;line-height:22px;\">Use the invite code from your invitation "
                + "email to choose your password (login screen, <b>Have an invite code?</b>). If that email "
                + "is gone or the code has expired, ask your Admin to send a new invitation.</p>";

        return new EmailMessage(to, "Finish setting up your StockFlow account", text,
                wrap("Your account is not set up yet", body));
    }

    // ---------- helpers ----------

    // ABCD2345 -> ABCD-2345 (easier to read and type). Six-digit codes stay as they are.
    private static String displayCode(String code) {
        return code.length() == 8 ? code.substring(0, 4) + "-" + code.substring(4) : code;
    }

    private static String esc(String value) {
        return HtmlUtils.htmlEscape(value);
    }

    private static String codeBox(String code) {
        return "<div style=\"font-family:Consolas,Menlo,monospace;font-size:28px;letter-spacing:4px;"
                + "font-weight:bold;background:#f3f4f6;border-radius:12px;padding:16px;"
                + "text-align:center;margin:12px 0 20px 0;\">" + esc(code) + "</div>";
    }

    private static String wrap(String heading, String bodyHtml) {
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;background:#f9fafb;padding:24px;">
                  <div style="max-width:480px;margin:0 auto;background:#ffffff;border-radius:16px;padding:32px;color:#111827;">
                    <div style="font-size:20px;font-weight:bold;margin-bottom:16px;">StockFlow</div>
                    <div style="font-size:18px;font-weight:bold;margin-bottom:12px;">%s</div>
                    %s
                    <div style="font-size:12px;color:#6b7280;margin-top:24px;">If you did not expect this email, you can ignore it.</div>
                  </div>
                </div>
                """.formatted(heading, bodyHtml);
    }
}