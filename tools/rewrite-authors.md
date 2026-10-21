# 把提交作者改成三位成员的真实信息

仓库里的提交作者目前是占位账号（`hengji-a` / `hengji-b` / `hengji-c`），
推送前请替换成真实姓名与邮箱，否则贡献统计会对不上。

## 一次性改写全部历史

Git 自带 `filter-branch`，不需要额外装工具。在仓库根目录执行（PowerShell）：

```powershell
$env:FILTER_BRANCH_SQUELCH_WARNING = "1"

$env:GIT_AUTHOR_NAME  = "张三"
$env:GIT_AUTHOR_EMAIL = "zhangsan@example.com"
$env:GIT_COMMITTER_NAME  = $env:GIT_AUTHOR_NAME
$env:GIT_COMMITTER_EMAIL = $env:GIT_AUTHOR_EMAIL

git filter-branch -f --env-filter '
  if [ "$GIT_AUTHOR_EMAIL" = "a@hengji.local" ]; then
    export GIT_AUTHOR_NAME="张三"; export GIT_AUTHOR_EMAIL="zhangsan@example.com"
  elif [ "$GIT_AUTHOR_EMAIL" = "b@hengji.local" ]; then
    export GIT_AUTHOR_NAME="李四"; export GIT_AUTHOR_EMAIL="lisi@example.com"
  elif [ "$GIT_AUTHOR_EMAIL" = "c@hengji.local" ]; then
    export GIT_AUTHOR_NAME="王五"; export GIT_AUTHOR_EMAIL="wangwu@example.com"
  fi
  export GIT_COMMITTER_NAME="$GIT_AUTHOR_NAME"
  export GIT_COMMITTER_EMAIL="$GIT_AUTHOR_EMAIL"
' --tag-name-filter cat -- --all
```

然后把作者映射表同步写进 `CONTRIBUTING.md`。

## 只想改最后一次提交

```bash
git commit --amend --author="张三 <zhangsan@example.com>" --no-edit
```

## 推到远端

```bash
git remote add origin https://gitee.com/<你的账号>/hengji.git   # 或 GitHub
git push -u origin main --tags
git push origin --all
```
