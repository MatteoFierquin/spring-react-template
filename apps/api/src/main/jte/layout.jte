@import gg.jte.Content
@import dev.template.api.common.mail.MailI18n
@param MailI18n t
@param Content content
<!DOCTYPE html>
<html lang="${t.lang()}">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
</head>
<body style="margin:0;padding:0;background:#f4f4f5;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#18181b;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background:#f4f4f5;padding:32px 16px;">
    <tr>
        <td align="center">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:520px;background:#ffffff;border-radius:12px;padding:32px;">
                <tr><td style="font-size:18px;font-weight:600;padding-bottom:24px;">${t.appName()}</td></tr>
                <tr><td style="font-size:15px;line-height:1.6;">${content}</td></tr>
            </table>
            <p style="font-size:12px;color:#71717a;margin-top:16px;">${t.get("layout.footer")}</p>
        </td>
    </tr>
</table>
</body>
</html>
