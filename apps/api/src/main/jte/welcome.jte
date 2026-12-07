@import dev.template.api.common.mail.MailI18n
@param MailI18n t
@param String name
@param String link
@template.layout(t = t, content = @`
    <p>${t.get("greeting", name)}</p>
    <p>${t.get("welcome.intro")}</p>
    @template.button(href = link, label = t.get("welcome.action"))
`)
