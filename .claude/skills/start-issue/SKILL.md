---
name: start-issue
description: tkr-filer の作業単位「issue」を開始する。明示的に呼ばれたときや「issueを開始して」などで指示された時。
---

# issue を開始する

`.claude/rules/issue-workflow.md` の流れのうち、「開始」のとこだけやる。
スキル引数でやりたいことを指定されていればその内容で、
引数なしで呼ばれた場合はやりたいことをユーザーに尋ねてから「開始」のフェーズに入る。
