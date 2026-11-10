# 로컬에서 EC2 DB 연결해 데이터 관리하기

내 PC 에서 백엔드와 어드민을 띄우되, 데이터는 EC2 에 떠 있는 MySQL 을 쓰는 방법.
운영 데이터를 어드민 화면으로 보거나 고칠 때, 또는 백엔드 코드를 고치면서 실제 데이터로
확인할 때 쓴다.

## 전체 그림

```
[ 내 PC ]                                    [ EC2 ]

어드민 :5173                                  nginx :443
    │ /api/*                                      │
    ▼ (vite 프록시가 /api 를 떼고 전달)              ▼
백엔드 :8080                                  log-api :8080
    │                                             │
    └──▶ 127.0.0.1:13306 ═══SSH 터널═══▶ 127.0.0.1:3306 ──▶ mysql8
```

어드민은 DB 에 직접 붙지 않는다. 항상 `어드민 → 백엔드 → DB` 순서다.
그래서 "DB 를 EC2 것으로 바꾼다"는 건 **백엔드가 보는 DB 를 바꾼다**는 뜻이고,
그 설정이 `remote-db` 프로필이다.

## 왜 SSH 터널인가

EC2 의 MySQL 은 도커 네트워크 안에서만 보이고, 3306 포트를 인터넷에 열지 않았다.
포트를 열면 비밀번호 하나가 유일한 방어선이 되기 때문이다.

SSH 터널은 **이미 뚫려 있는 SSH 통로에 짐칸을 하나 더 붙이는 것**이다.
내 PC 의 13306 으로 보낸 것이 SSH 를 타고 건너가 EC2 의 3306 으로 들어간다.
밖에서 보면 여전히 SSH 포트 하나만 열려 있다.

## 사전 준비 (EC2 에서 한 번만)

MySQL 컨테이너가 포트를 하나도 안 열어두면 터널이 닿을 곳이 없다.
**루프백에만** 열어준다.

```bash
docker rm -f mysql8

docker run -d --name mysql8 \
  --network log-net \
  -p 127.0.0.1:3306:3306 \
  -e MYSQL_ROOT_PASSWORD='<비밀번호>' \
  -e TZ=Asia/Seoul \
  -v mysql8-data:/var/lib/mysql \
  --restart unless-stopped \
  mysql:8
```

- **`127.0.0.1:` 을 꼭 붙인다.** 없으면(`-p 3306:3306`) 인터넷 전체에 MySQL 이 열린다.
  붙이면 EC2 자기 자신에서만 보이고, SSH 로 들어온 터널은 EC2 안에서 출발하니 닿는다.
- 데이터는 `mysql8-data` 볼륨에 있어서 컨테이너를 지워도 남는다.
- 비밀번호는 볼륨이 처음 만들어질 때 정해진다. 기존 볼륨을 쓰면 이 값은 무시된다.

컨테이너를 새로 만들면 내부 주소가 바뀌므로 **`log-api` 도 재시작**한다.

```bash
docker restart log-api
curl -s -o /dev/null -w "%{http_code}\n" http://localhost/contents -H 'X-User-Id: 1'
```

`200` 이면 EC2 쪽은 정상이다.

## 실행 (내 PC, 터미널 3개)

### 1) SSH 터널 — 계속 열어둔다

```bash
ssh -i ~/your-key.pem -N -L 13306:127.0.0.1:3306 ec2-user@hapypupy.com
```

`-N` 은 "명령은 실행하지 말고 터널만 유지하라"는 뜻이다. 아무 출력 없이 멈춰 있으면 정상.
백그라운드로 보내려면 `-f` 를 더 붙인다. 그 경우 끝낼 때는 이렇게 한다.

```bash
lsof -ti tcp:13306 | xargs kill
```

### 2) 백엔드

```bash
cd log
SPRING_PROFILES_ACTIVE=remote-db ./gradlew bootRun
```

`The following 1 profile is active: "remote-db"` 와
`Started LogApplicationKt in ...` 이 보이면 성공이다.

DB 접속 정보와 카카오 키는 `config/application-remote-db.yaml` 에 들어 있다.
이 파일은 `.gitignore` 에 등록돼 있어 커밋되지 않는다.

### 3) 어드민

```bash
cd log-admin
pnpm install
pnpm dev
```

브라우저에서 `http://localhost:5173`.

`vite.config.ts` 의 프록시가 `/api/*` 를 `http://localhost:8080` 으로 넘기므로
어드민 설정은 건드릴 필요가 없다.

## DB 를 직접 들여다볼 때

터널이 열려 있으면 평범한 로컬 MySQL 처럼 붙으면 된다.

**명령줄**

```bash
mysql -h 127.0.0.1 -P 13306 -u root -p log
```

**DBeaver · IntelliJ Database 등 GUI 도구**

| 항목 | 값 |
|---|---|
| Host | `127.0.0.1` |
| Port | `13306` |
| Database | `log` |
| User | `root` |
| Password | `application-remote-db.yaml` 참고 |

> GUI 도구에 SSH 터널 기능이 내장돼 있으면 그걸 써도 된다.
> 그 경우 Host 는 `127.0.0.1`, Port 는 `3306` 으로 두고 SSH 설정만 채운다.

## 백업 · 복원

```bash
# 백업 (터널 열린 상태)
mysqldump -h 127.0.0.1 -P 13306 -u root -p \
  --single-transaction --routines log > log-$(date +%Y%m%d).sql

# 복원 — 덮어쓰므로 주의
mysql -h 127.0.0.1 -P 13306 -u root -p log < log-20260912.sql
```

`--single-transaction` 은 백업 중 테이블을 잠그지 않게 해준다. 서비스가 돌고 있을 때 필요하다.

## 자주 겪는 문제

**`Connection refused` 로 백엔드가 안 뜬다**
→ 터널이 안 열려 있다. 1) 번 터미널을 확인한다.
   `remote-db` 프로필은 DB 에 못 붙으면 일부러 기동을 멈춘다.

**`Access denied for user 'root'`**
→ 비밀번호가 틀렸다. `application-remote-db.yaml` 의 값과
   EC2 의 `MYSQL_ROOT_PASSWORD` 가 같은지 확인한다.

**`Address already in use` (터널 열 때)**
→ 13306 을 이미 누가 쓰고 있다. `lsof -i :13306` 으로 확인하고 정리한다.

**책 검색만 401 이 난다**
→ 카카오 키가 비어 있다. `application-remote-db.yaml` 의 `kakao.rest-api-key` 를 확인한다.

**어드민에서 데이터가 안 보인다**
→ 백엔드가 어느 DB 를 보는지부터 확인한다.
   백엔드 로그의 `profile is active` 줄이 `remote-db` 인지 본다.

## 주의

**실제 서비스 데이터를 직접 만진다.**
어드민에서 신고 승인·콘텐츠 삭제 같은 버튼을 누르면 운영 데이터가 바로 바뀐다.
`ddl-auto: none` 으로 테이블 구조는 지켜지지만 데이터는 막아주지 않는다.

조회만 할 거라면 읽기 전용 계정을 만들어 쓴다.

```bash
# EC2 에서
docker exec mysql8 mysql -uroot -p'<비밀번호>' -e "
CREATE USER 'log_ro'@'%' IDENTIFIED BY '<읽기전용비번>';
GRANT SELECT ON log.* TO 'log_ro'@'%';
FLUSH PRIVILEGES;"
```

그다음 `application-remote-db.yaml` 의 `username`·`password` 를 이 계정으로 바꾸면
쓰기 시도가 아예 실패한다.

**이 파일을 `src/main/resources/` 로 옮기지 말 것.**
거기에 두면 빌드할 때 jar 안으로 들어가고, 그 jar 로 만든 도커 이미지를 공개 저장소에
올리면 DB 비밀번호와 API 키가 그대로 노출된다. `.gitignore` 는 git 만 막을 뿐
빌드 산출물은 막아주지 못한다.

`config/` 는 빌드 대상이 아니라서 jar 에 들어가지 않으면서도,
Spring Boot 가 실행할 때 자동으로 읽어준다. 그래서 여기에 둔다.
