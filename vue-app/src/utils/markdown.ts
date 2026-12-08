import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'

/**
 * 助手回答的 Markdown 渲染。
 * <para>html: false + DOMPurify 白名单：模型输出视为不可信内容，禁用原始 HTML 与脚本。</para>
 */
const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true
})

const defaultLinkOpen =
  md.renderer.rules.link_open ??
  ((tokens, idx, options, _env, self) => self.renderToken(tokens, idx, options))

md.renderer.rules.link_open = (tokens, idx, options, env, self) => {
  const token = tokens[idx]
  if (token) {
    token.attrSet('target', '_blank')
    token.attrSet('rel', 'noopener noreferrer')
  }
  return defaultLinkOpen(tokens, idx, options, env, self)
}

const ALLOWED_TAGS = [
  'p', 'br', 'strong', 'em', 'del', 'code', 'pre', 'blockquote',
  'ul', 'ol', 'li', 'table', 'thead', 'tbody', 'tr', 'th', 'td',
  'a', 'hr', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6'
]

/** 渲染为可安全 v-html 的 HTML 字符串 */
export function renderMarkdown(source: string): string {
  return DOMPurify.sanitize(md.render(source), {
    ALLOWED_TAGS,
    ALLOWED_ATTR: ['href', 'target', 'rel', 'class']
  })
}
