package com.chefsystem.util;

public class EmailTemplates {

    public static String getOtpTemplate(String name, String otp, String actionText) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "    <style>" +
                "        body { font-family: 'Inter', sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f4f4f7; }"
                +
                "        .container { max-width: 600px; margin: 40px auto; background: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 15px rgba(0,0,0,0.05); }"
                +
                "        .header { background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%); padding: 30px; text-align: center; color: white; }"
                +
                "        .content { padding: 40px; }" +
                "        .otp-box { background: #f8fafc; border: 2px dashed #e2e8f0; border-radius: 12px; padding: 25px; text-align: center; margin: 30px 0; }"
                +
                "        .otp-code { font-size: 32px; font-weight: 800; letter-spacing: 5px; color: #4f46e5; margin: 0; }"
                +
                "        .footer { padding: 20px; text-align: center; font-size: 12px; color: #94a3b8; background: #f8fafc; }"
                +
                "        .button { display: inline-block; padding: 12px 24px; background: #4f46e5; color: white; text-decoration: none; border-radius: 6px; font-weight: 600; margin-top: 20px; }"
                +
                "    </style>" +
                "</head>" +
                "<body>" +
                "    <div class='container'>" +
                "        <div class='header'>" +
                "            <h1 style='margin:0; font-size: 24px;'>ChefSystem</h1>" +
                "        </div>" +
                "        <div class='content'>" +
                "            <h2 style='margin-top:0;'>Hello " + name + ",</h2>" +
                "            <p>Welcome to ChefSystem! To complete your " + actionText
                + ", please use the verification code below:</p>" +
                "            <div class='otp-box'>" +
                "                <p style='margin:0 0 10px 0; color: #64748b; font-size: 14px; font-weight: 600;'>VERIFICATION CODE</p>"
                +
                "                <h1 class='otp-code'>" + otp + "</h1>" +
                "            </div>" +
                "            <p style='font-size: 14px; color: #64748b;'>This code handles your security and will expire in 10 minutes. If you did not request this code, please ignore this email.</p>"
                +
                "        </div>" +
                "        <div class='footer'>" +
                "            <p>&copy; 2026 Shiv Kumar Thakur. All rights reserved.</p>" +
                "        </div>" +
                "    </div>" +
                "</body>" +
                "</html>";
    }

    public static String getNotificationTemplate(String title, String message, String actionText, String actionUrl) {
        String buttonHtml = (actionUrl != null && !actionUrl.isEmpty())
                ? "<div style='margin-top: 30px;'><a href='http://localhost:8080" + actionUrl + "' class='button'>"
                        + (actionText != null ? actionText : "View Details") + "</a></div>"
                : "";

        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "    <style>" +
                "        body { font-family: 'Inter', sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f4f4f7; }"
                +
                "        .container { max-width: 600px; margin: 40px auto; background: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 15px rgba(0,0,0,0.05); }"
                +
                "        .header { background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%); padding: 30px; text-align: center; color: white; }"
                +
                "        .content { padding: 40px; }" +
                "        .footer { padding: 20px; text-align: center; font-size: 12px; color: #94a3b8; background: #f8fafc; }"
                +
                "        .button { display: inline-block; padding: 12px 24px; background: #4f46e5; color: white; text-decoration: none; border-radius: 6px; font-weight: 600; font-size: 16px; }"
                +
                "    </style>" +
                "</head>" +
                "<body>" +
                "    <div class='container'>" +
                "        <div class='header'>" +
                "            <h1 style='margin:0; font-size: 24px;'>ChefSystem</h1>" +
                "        </div>" +
                "        <div class='content'>" +
                "            <h2 style='margin-top:0; color: #4f46e5;'>" + title + "</h2>" +
                "            <p style='color: #334155; font-size: 16px; line-height: 1.6;'>" + message + "</p>" +
                "            " + buttonHtml +
                "        </div>" +
                "        <div class='footer'>" +
                "            <p>&copy; 2026 Shiv Kumar Thakur. All rights reserved.</p>" +
                "        </div>" +
                "    </div>" +
                "</body>" +
                "</html>";
    }
}
