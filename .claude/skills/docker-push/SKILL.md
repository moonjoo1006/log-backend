---
name: docker-push
description: 백엔드 jar를 빌드하고 linux/amd64 도커 이미지를 만들어 Docker Hub(mooooonjoo/log)에 푸시한다. 태그는 YYMMDDvN 형식이며 같은 날 다시 올리면 N이 1씩 오른다.
disable-model-invocation: true
allowed-tools:
  - Bash
---

# 도커 이미지 빌드 & 푸시

모든 출력은 한국어로 작성한다. 명령은 Bash 도구로 `log-backend` 루트에서 실행한다.

- 이미지 저장소: `mooooonjoo/log`
- 태그 형식: `YYMMDDvN` (예: `261020v1`). 같은 날 두 번째면 `261020v2`.

---

## Step 1: 사전 확인

```bash
docker info --format '{{.ServerVersion}}'
```

실패하면 "Docker Desktop을 실행해주세요"라고 안내하고 종료한다.

---

## Step 2: 태그 결정

오늘 날짜로 이미 올라간 태그(Docker Hub)와 로컬 이미지 태그를 모두 보고, 가장 큰 N에 1을 더한다.
맥과 윈도우 양쪽에서 올리므로 Docker Hub를 기준으로 삼되, 아직 푸시 안 된 로컬 태그와도 겹치지 않게 한다.

```bash
TODAY=$(date +%y%m%d)
LAST=$( {
  curl -s "https://hub.docker.com/v2/repositories/mooooonjoo/log/tags?page_size=100&name=$TODAY" \
    | grep -o '"name":"[^"]*"' | cut -d'"' -f4
  docker images mooooonjoo/log --format '{{.Tag}}'
} | grep -E "^${TODAY}v[0-9]+$" | sed "s/^${TODAY}v//" | sort -n | tail -1 )
TAG="${TODAY}v$(( ${LAST:-0} + 1 ))"
echo "$TAG"
```

사용자에게 `이번 태그: <TAG>` 한 줄로 알리고 바로 다음 단계로 간다.

---

## Step 3: jar 빌드 (테스트 제외)

```bash
./gradlew clean bootJar -x test
```

실패하면 에러 요약을 보여주고 종료한다.

---

## Step 4: 이미지 빌드

EC2가 amd64라서 플랫폼을 고정한다.

```bash
docker build --platform linux/amd64 -t mooooonjoo/log:<TAG> .
```

---

## Step 5: 푸시

```bash
docker push mooooonjoo/log:<TAG>
```

`unauthorized` / `denied` / `authentication required` 에러가 나면,
사용자에게 프롬프트에 `! docker login`을 입력해 로그인한 뒤 다시 `/docker-push`를 실행하라고 안내하고 종료한다.
(이미 빌드된 이미지는 남아 있으므로, 재실행 시 같은 태그를 다시 쓰고 싶으면 `docker push mooooonjoo/log:<TAG>`만 하면 된다고 함께 알려준다.)

---

## Step 6: 완료 보고

```
## 푸시 완료
- 이미지: mooooonjoo/log:<TAG>
- digest: <push 출력의 sha256:...>
- EC2에서 받기: docker pull mooooonjoo/log:<TAG>
```
