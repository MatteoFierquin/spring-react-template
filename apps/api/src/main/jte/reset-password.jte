@import dev.template.api.common.mail.MailI18n
@param MailI18n t
@param String name
@param String link
@param long minutes
@template.layout(t = t, content = @`
    <p>${t.get("greeting", name)}</p>
    <p>${t.get("reset.intro")}</p>
    @template.button(href = link, label = t.get("reset.action"))
    <p style="font-size:13px;color:#71717a;">${t.get("reset.expires", minutes)}</p>
    <p style="font-size:13px;color:#71717a;">${t.get("reset.ignore")}</p>
`)
