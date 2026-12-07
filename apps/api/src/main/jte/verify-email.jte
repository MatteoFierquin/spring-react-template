@import dev.template.api.common.mail.MailI18n
@param MailI18n t
@param String name
@param String link
@template.layout(t = t, content = @`
    <p>${t.get("greeting", name)}</p>
    <p>${t.get("verify.intro")}</p>
    @template.button(href = link, label = t.get("verify.action"))
    <p style="font-size:13px;color:#71717a;">${t.get("verify.ignore")}</p>
`)
