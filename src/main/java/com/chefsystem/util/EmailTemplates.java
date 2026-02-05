package com.chefsystem.util;

public class EmailTemplates {

        public static String getOtpTemplate(String name, String otp, String actionText) {
                return "<!DOCTYPE html>" +
                                "<html>" +
                                "<head>" +
                                "    <meta charset='UTF-8'>" +
                                "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                                "    <style>" +
                                "        @import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap');"
                                +
                                "        body { font-family: 'Plus Jakarta Sans', 'Inter', sans-serif; line-height: 1.6; color: #1e293b; margin: 0; padding: 0; background-color: #f8fafc; }"
                                +
                                "        .wrapper { background-color: #f8fafc; padding: 40px 20px; }" +
                                "        .container { max-width: 500px; margin: 0 auto; background: #ffffff; border-radius: 24px; overflow: hidden; "
                                +
                                "                     box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1); border: 1px solid #f1f5f9; }"
                                +
                                "        .header { background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%); padding: 50px 30px; text-align: center; color: white; }"
                                +
                                "        .logo-text { font-size: 28px; font-weight: 800; color: #ffffff; letter-spacing: -1px; margin: 0; }"
                                +
                                "        .content { padding: 40px 30px; text-align: center; }" +
                                "        .otp-box { background: #f8fafc; border: 2px solid #e2e8f0; border-radius: 16px; padding: 30px; text-align: center; margin: 30px 0; }"
                                +
                                "        .otp-code { font-size: 36px; font-weight: 800; letter-spacing: 8px; color: #4f46e5; margin: 0; }"
                                +
                                "        .footer { padding: 25px; text-align: center; font-size: 12px; color: #94a3b8; background: #f8fafc; border-top: 1px solid #f1f5f9; }"
                                +
                                "    </style>" +
                                "</head>" +
                                "<body>" +
                                "    <div class='wrapper'>" +
                                "        <div class='container'>" +
                                "            <div class='header'>" +
                                "                <h1 class='logo-text'>CHEF SYSTEM</h1>" +
                                "            </div>" +
                                "            <div class='content'>" +
                                "                <h2 style='margin-top:0; color: #0f172a; font-size: 24px;'>Hello "
                                + name + ",</h2>" +
                                "                <p style='color: #475569;'>Your verification code for <strong>"
                                + actionText + "</strong> is below:</p>" +
                                "                <div class='otp-box'>" +
                                "                    <p style='margin:0 0 15px 0; color: #94a3b8; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: 1px;'>Verification Code</p>"
                                +
                                "                    <h1 class='otp-code'>" + otp + "</h1>" +
                                "                </div>" +
                                "                <p style='font-size: 14px; color: #94a3b8;'>This code is valid for 10 minutes. If you did not request this, please ignore this email.</p>"
                                +
                                "            </div>" +
                                "            <div class='footer'>" +
                                "                <p>&copy; 2026 ChefSystem Inc. All rights reserved.</p>" +
                                "            </div>" +
                                "        </div>" +
                                "    </div>" +
                                "</body>" +
                                "</html>";
        }

        public static String getNotificationTemplate(String title, String message, String actionText,
                        String actionUrl) {
                String buttonHtml = (actionUrl != null && !actionUrl.isEmpty())
                                ? "<div style='margin-top: 35px; text-align: center;'>" +
                                                "    <a href='https://chefservice.in" + actionUrl + "' " +
                                                "       style='background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%); color: #ffffff; padding: 14px 32px; "
                                                +
                                                "              text-decoration: none; border-radius: 8px; font-weight: 700; font-size: 16px; "
                                                +
                                                "              display: inline-block; box-shadow: 0 4px 12px rgba(79, 70, 229, 0.3);'>"
                                                +
                                                (actionText != null ? actionText : "View Details") + "</a></div>"
                                : "";

                return "<!DOCTYPE html>" +
                                "<html>" +
                                "<head>" +
                                "    <meta charset='UTF-8'>" +
                                "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                                "    <style>" +
                                "        @import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap');"
                                +
                                "        body { font-family: 'Plus Jakarta Sans', 'Inter', -apple-system, blinkmacsystemfont, 'Segoe UI', roboto, oxygen, ubuntu, cantarell, 'Open Sans', 'Helvetica Neue', sans-serif; "
                                +
                                "               line-height: 1.6; color: #1e293b; margin: 0; padding: 0; background-color: #f8fafc; }"
                                +
                                "        .wrapper { background-color: #f8fafc; padding: 40px 20px; }" +
                                "        .container { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 24px; overflow: hidden; "
                                +
                                "                     box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04); border: 1px solid #f1f5f9; }"
                                +
                                "        .header { background: #4f46e5; background: linear-gradient(135deg, #4f46e5 0%, #1e1b4b 100%); padding: 60px 40px; text-align: center; position: relative; overflow: hidden; }"
                                +
                                "        .header::before { content: ''; position: absolute; top: -50%; left: -50%; width: 200%; height: 200%; "
                                +
                                "                         background: radial-gradient(circle at center, rgba(255,255,255,0.1) 0%, transparent 70%); }"
                                +
                                "        .logo-text { font-size: 32px; font-weight: 800; color: #ffffff; letter-spacing: -1px; margin: 0; position: relative; z-index: 1; }"
                                +
                                "        .content { padding: 50px 40px; background: #ffffff; }" +
                                "        .title { color: #0f172a; font-size: 26px; font-weight: 800; margin-bottom: 20px; letter-spacing: -0.5px; text-align: center; }"
                                +
                                "        .message { color: #475569; font-size: 17px; line-height: 1.8; text-align: center; margin-bottom: 0; }"
                                +
                                "        .divider { height: 1px; background: #f1f5f9; margin: 40px 0; }" +
                                "        .footer { padding: 30px; text-align: center; font-size: 13px; color: #94a3b8; background: #f8fafc; border-top: 1px solid #f1f5f9; }"
                                +
                                "        .footer p { margin: 5px 0; }" +
                                "        .social-links { margin-bottom: 20px; }" +
                                "        .social-link { color: #6366f1; text-decoration: none; font-weight: 600; margin: 0 10px; }"
                                +
                                "    </style>" +
                                "</head>" +
                                "<body>" +
                                "    <div class='wrapper'>" +
                                "        <div class='container'>" +
                                "            <div class='header'>" +
                                "                <h1 class='logo-text'>CHEF SYSTEM</h1>" +
                                "                <p style='color: rgba(255,255,255,0.8); margin-top: 10px; font-weight: 500;'>The Premium Chef Experience</p>"
                                +
                                "            </div>" +
                                "            <div class='content'>" +
                                "                <h2 class='title'>" + title + "</h2>" +
                                "                <p class='message'>" + message + "</p>" +
                                "                " + buttonHtml +
                                "                <div class='divider'></div>" +
                                "                <p style='font-size: 14px; color: #94a3b8; text-align: center;'>This is an automated notification from the ChefSystem platform. If you have any questions, please contact our support team.</p>"
                                +
                                "            </div>" +
                                "            <div class='footer'>" +
                                "                <div class='social-links'>" +
                                "                    <a href='https://chefservice.in/legal/PRIVACY' class='social-link'>Privacy</a>"
                                +
                                "                    <a href='https://chefservice.in/legal/TERMS' class='social-link'>Terms</a>"
                                +
                                "                    <a href='mailto:shivkumarthakur9693@gmail.com' class='social-link'>Support</a>"
                                +
                                "                </div>" +
                                "                <p>&copy; 2026 ChefSystem Inc. All rights reserved.</p>" +
                                "                <p>Designed with ❤️ for our premium community.</p>" +
                                "            </div>" +
                                "        </div>" +
                                "    </div>" +
                                "</body>" +
                                "</html>";
        }
}
