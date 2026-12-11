# Guia de deploy na Hostinger via GitHub Actions

Este guia prepara a VPS e o GitHub para publicar o sistema automaticamente. O GitHub Actions executa os testes e scans, publica as imagens no Docker Hub e, depois de um push na `main`, conecta à VPS por SSH para atualizar os containers.

Não é necessário compilar ou enviar imagens manualmente. Pull requests fazem validações, mas **não publicam nem fazem deploy**. O deploy ocorre depois que as alterações são integradas à `main`.

> **Segurança:** não coloque senhas, tokens ou chaves privadas neste guia, no repositório, em prints ou nesta conversa. A senha de `root` compartilhada anteriormente deve ser trocada. O workflow usa chave SSH, nunca essa senha.

## Antes de começar

Você precisa de:

- Acesso ao repositório `geo-vitoriano/projeto-mao-de-obra` e às configurações do GitHub.
- Acesso ao painel Hostinger e ao terminal da VPS.
- Git Bash no Windows.
- Acesso à conta Docker Hub que publica as imagens do projeto.
- IP público da VPS atual. **Não reutilize o IP de outro projeto ou servidor.**

Este guia acompanha a configuração atual em que o usuário SSH é `root`. Para produção, prefira criar um usuário dedicado e atualizar `HOSTINGER_USER` e o `authorized_keys` para esse usuário.

## Parte 1 — Identificar a conexão da VPS

No terminal conectado à VPS:

```bash
whoami
printf '%s\n' "$SSH_CONNECTION" | awk '{print "IP_SERVIDOR=" $3 "\nPORTA_SSH=" $4}'
```

- `whoami` mostra o usuário SSH. Com a configuração atual, deve mostrar `root`.
- `IP_SERVIDOR` é o endereço usado nesta conexão; confirme o IP público no painel Hostinger em **VPS → Gerenciar → Visão geral**.
- `PORTA_SSH` normalmente é `22`.

No GitHub, `HOSTINGER_HOST` recebe somente o IP ou hostname — sem `root@`. `HOSTINGER_USER` recebe somente o nome do usuário.

## Parte 2 — Criar uma chave SSH para o GitHub Actions

### Passo 1. Abrir o Git Bash na pasta do projeto

Abra o Git Bash na raiz do repositório e confira:

```bash
pwd
ls
```

Você deve ver `docker-compose.yml`, `Caddyfile` e a pasta `.github`.

### Passo 2. Criar uma chave Ed25519

No Git Bash do seu computador — **não** no terminal `root@...` da VPS:

```bash
mkdir -p ~/.ssh
ssh-keygen -t ed25519 -C "github-actions-hostinger" -f ~/.ssh/hostinger_deploy
```

Quando pedir uma senha para a chave, pressione **Enter** duas vezes. O workflow usa uma chave sem senha para conseguir conectar sem interação.

Se o comando avisar que o arquivo já existe, não o sobrescreva sem conferir; escolha outro nome e use esse mesmo nome nos comandos seguintes.

### Passo 3. Autorizar somente a chave pública na VPS

No Git Bash, copie a **chave pública**:

```bash
clip.exe < ~/.ssh/hostinger_deploy.pub
```

No terminal da VPS, abra o arquivo de chaves autorizadas:

```bash
mkdir -p /root/.ssh
chmod 700 /root/.ssh
nano /root/.ssh/authorized_keys
```

Cole a chave pública em uma linha. Ela começa com `ssh-ed25519`. No nano, salve com **Ctrl+O**, **Enter**, **Ctrl+X**. Depois ajuste e valide:

```bash
chmod 600 /root/.ssh/authorized_keys
ssh-keygen -lf /root/.ssh/authorized_keys
```

O último comando deve exibir uma impressão digital `ED25519`. Se disser que o arquivo não é uma chave pública, confira se a linha pública foi colada e salva corretamente. **Não coloque a chave privada nesse arquivo.**

### Passo 4. Validar a chave de host do servidor

Primeiro, no terminal da VPS, consulte a impressão digital da chave de host:

```bash
ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub
```

No Git Bash, substitua os valores pelos da VPS atual e colete a chave apresentada pelo servidor:

```bash
HOST=IP_PUBLICO_DA_VPS
PORT=22
ssh-keyscan -t ed25519 -p "$PORT" "$HOST" > ~/.ssh/hostinger_known_hosts
ssh-keygen -lf ~/.ssh/hostinger_known_hosts
```

Compare as impressões digitais: a exibida no Git Bash deve ser igual à exibida no terminal da VPS. **Não use a saída do `ssh-keyscan` sem fazer essa comparação.** Depois de validar, copie a linha `known_hosts`:

```bash
clip.exe < ~/.ssh/hostinger_known_hosts
```

Ela será cadastrada no secret `HOSTINGER_KNOWN_HOSTS`.

Mantenha `HOST` e `PORT` definidos na mesma janela do Git Bash para os próximos comandos. Se abrir outra janela, defina-os novamente.

### Passo 5. Testar o login por chave

No Git Bash, ainda com o IP e a porta corretos:

```bash
ssh -i ~/.ssh/hostinger_deploy \
  -p "$PORT" \
  -o IdentitiesOnly=yes \
  -o "UserKnownHostsFile=$HOME/.ssh/hostinger_known_hosts" \
  -o StrictHostKeyChecking=yes \
  root@"$HOST"
```

O comando deve abrir uma sessão sem pedir a senha de `root`. Se pedir senha ou falhar na validação do host, pare e corrija a chave ou o fingerprint antes de configurar o workflow.

## Parte 3 — Configurar os secrets no GitHub

No repositório, abra **Settings → Secrets and variables → Actions → Repository secrets → New repository secret**. Cadastre cada nome exatamente como listado; não os crie em **Variables**.

| Secret | Valor |
| --- | --- |
| `DOCKERHUB_USERNAME` | Usuário Docker Hub usado para publicar as imagens |
| `DOCKERHUB_TOKEN` | Token Docker Hub com permissão de escrita nas imagens |
| `DOCKERHUB_READ_USERNAME` | Usuário Docker Hub para baixar as imagens na VPS |
| `DOCKERHUB_READ_TOKEN` | Token Docker Hub com permissão somente de leitura/pull |
| `HOSTINGER_HOST` | IP público ou hostname da VPS atual, sem `root@` |
| `HOSTINGER_USER` | `root` para a configuração descrita neste guia |
| `HOSTINGER_SSH_PORT` | Número da porta SSH, normalmente `22` |
| `HOSTINGER_SSH_KEY` | Conteúdo completo da chave **privada** `hostinger_deploy` |
| `HOSTINGER_KNOWN_HOSTS` | Linha `known_hosts` copiada após comparar o fingerprint |
| `HOSTINGER_DEPLOY_PATH` | `/opt/mao-de-obra` |

Para copiar a chave privada no Git Bash e colá-la diretamente no secret:

```bash
clip.exe < ~/.ssh/hostinger_deploy
```

Ela começa com `-----BEGIN OPENSSH PRIVATE KEY-----`. Nunca a cole no servidor, em um arquivo do repositório ou numa conversa. Se os secrets de publicação já existirem, não é necessário recriá-los.

## Parte 4 — Preparar a configuração de produção na VPS

### Passo 6. Confirmar Docker e Docker Compose

No terminal da VPS:

```bash
docker --version
docker compose version
```

O Docker Engine e o plugin Docker Compose v2 precisam estar instalados. Se algum comando não existir, instale e valide o Docker na VPS antes de rodar o deploy.

### Passo 7. Criar ou atualizar `.env.production`

O workflow envia `docker-compose.yml` e `Caddyfile`, mas **não envia nem substitui** `.env.production`.

No Git Bash, na raiz do projeto, envie somente o modelo sem segredos:

```bash
scp -i ~/.ssh/hostinger_deploy \
  -P "$PORT" \
  -o "UserKnownHostsFile=$HOME/.ssh/hostinger_known_hosts" \
  -o StrictHostKeyChecking=yes \
  .env.production.example \
  root@"$HOST":/tmp/mao-de-obra.env.production.example
```

No terminal da VPS, crie o diretório e copie o modelo apenas se ainda não existir um arquivo de produção:

```bash
mkdir -p /opt/mao-de-obra
if [ ! -f /opt/mao-de-obra/.env.production ]; then
  cp /tmp/mao-de-obra.env.production.example /opt/mao-de-obra/.env.production
else
  echo ".env.production já existe; não foi sobrescrito."
fi
chmod 600 /opt/mao-de-obra/.env.production
nano /opt/mao-de-obra/.env.production
```

No nano, ajuste os valores reais:

- `SITE_DOMAIN`: domínio que aponta para o IP público **desta** VPS. O valor que já vem no exemplo precisa ser conferido; não presuma que pertence ao servidor atual. O Caddy usa esse domínio para emitir HTTPS.
- `DB_PASSWORD`: senha forte e exclusiva do PostgreSQL.
- `JWT_SEGREDO`: segredo aleatório com pelo menos 32 caracteres.
- `ADMIN_EMAIL`, `ADMIN_NOME` e `ADMIN_SENHA`: dados do primeiro administrador.
- Mantenha `SWAGGER_HABILITADO=false`, `SPRING_JPA_SHOW_SQL=false` e `WEB_PORTA=127.0.0.1:8080` em produção.
- Se a VPS já tiver dados, **não altere `COMPOSE_PROJECT_NAME`**: o modelo usa o nome dos volumes da configuração de produção existente.

Para gerar segredos no terminal da VPS, rode `openssl rand -hex 32` e copie o resultado diretamente para o `.env.production`; não o envie em mensagens. Salve o arquivo no nano com **Ctrl+O**, **Enter**, **Ctrl+X**. Nunca o copie para o repositório.

No painel Hostinger, confirme que o domínio resolve para o IP público desta VPS e que as portas TCP `80` e `443` estão liberadas. A porta SSH também precisa estar acessível pelo runner do GitHub Actions.

### Passo 8. Fazer backup se já houver dados de produção

Se já existe um PostgreSQL em execução para o projeto, faça backup antes do primeiro deploy. Não execute `docker compose down -v`: isso apagaria os volumes do banco.

Quando o Compose estiver no diretório de deploy e o serviço `db` estiver ativo:

```bash
cd /opt/mao-de-obra
mkdir -p /root/backups
docker compose --env-file .env.production --profile prod exec -T db \
  sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' \
  > "/root/backups/maodeobra-$(date +%F-%H%M).sql"
ls -lh /root/backups/
```

Confirme que o arquivo de backup existe e não está vazio antes de atualizar uma instalação com dados.

## Parte 5 — Executar e conferir o deploy

### Passo 9. Integrar as alterações à `main`

O workflow em [.github/workflows/ci-cd.yml](../.github/workflows/ci-cd.yml) publica as imagens `italo12346/mao-de-obra` e `italo12346/mao-de-obra-frontend` no Docker Hub e depois conecta à VPS.

- Em pull requests, os testes e scans rodam, mas o deploy aparece como **skipped**. Isso é esperado.
- Depois de integrar o PR à `main`, um push bem-sucedido publica a tag `prod` e a tag `sha-<commit-completo>`. O deploy baixa a tag SHA dessa execução.
- A imagem já existir no Docker Hub não inicia o deploy de um PR.

No GitHub, abra **Actions → CI/CD → execução do push na `main`**. O job `Deploy na Hostinger` deve ficar verde.

### Passo 10. Verificar os containers e o site

Na VPS:

```bash
cd /opt/mao-de-obra
docker compose --env-file .env.production --profile prod ps
docker compose --env-file .env.production --profile prod logs --tail=100 api web proxy
```

No Git Bash, substitua pelo domínio configurado em `SITE_DOMAIN`:

```bash
curl -fsS https://SEU_DOMINIO/actuator/health
```

O health check deve retornar `{"status":"UP"}` e o site deve abrir em HTTPS.

## Se algo der errado

| Mensagem ou situação | O que conferir |
| --- | --- |
| `Configure o secret HOSTINGER_USER` ou outro secret | Confira se foi criado como **Repository secret**, com o nome exato, em Settings → Secrets and variables → Actions. |
| `Permission denied (publickey)` | Confirme que a chave pública está em `/root/.ssh/authorized_keys` e que a chave privada correspondente está em `HOSTINGER_SSH_KEY`. |
| Chave SSH inválida ou pede passphrase | Gere uma chave de deploy sem passphrase e atualize o secret com o arquivo privado completo. |
| Erro de `known_hosts` | Compare novamente o fingerprint da VPS e confirme host e porta na linha do secret `HOSTINGER_KNOWN_HOSTS`. |
| `unauthorized` ao baixar do Docker Hub | Confira `DOCKERHUB_READ_USERNAME` e use em `DOCKERHUB_READ_TOKEN` um token de leitura/pull. |
| `.env.production` não encontrado ou variável obrigatória ausente | Crie e valide `/opt/mao-de-obra/.env.production`; o workflow não o transfere. |
| `Deploy na Hostinger` aparece como **skipped** | Verifique se a execução foi de um pull request. O deploy só roda em push para `main`. |
| Site indisponível após deploy | Consulte `docker compose ... ps` e os logs de `api`, `web` e `proxy`; confira domínio, DNS e firewall das portas 80/443. |

## Checklist

- [ ] IP e porta da VPS confirmados no painel Hostinger.
- [ ] Chave pública autorizada no usuário SSH; teste por chave sem senha concluído.
- [ ] Fingerprint SSH verificado e secrets do GitHub cadastrados.
- [ ] Docker Engine e Compose v2 disponíveis na VPS.
- [ ] `.env.production` preenchido, protegido e fora do Git.
- [ ] DNS aponta para a VPS; portas 80/443 liberadas.
- [ ] Backup feito se já existirem dados.
- [ ] Alterações integradas à `main`; job `Deploy na Hostinger` concluído.
- [ ] Health check e site HTTPS conferidos.
