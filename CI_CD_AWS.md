# Tutorial: Configurando CI/CD com GitLab para Deploy na AWS (EC2)

Este documento detalha o processo de criacao de um pipeline de Integracao Continua (CI) e Entrega Continua (CD) utilizando o GitLab CI/CD para automatizar o build, teste e deploy de uma aplicacao Java em duas instancias EC2 na AWS: uma para **Homologacao (staging)** e outra para **Producao (production)**.

## Sumario

1.  **Visao Geral do Fluxo**
2.  **Pre-requisitos**
3.  **Passo 1: Configuracao do Ambiente na AWS**
    *   Criacao de Chave SSH
    *   Criacao de Instancias EC2 (Homologacao e Producao)
    *   Configuracao de Security Groups
4.  **Passo 2: Configuracao do Projeto no GitLab**
    *   Adicionando o Projeto ao GitLab
    *   Configurando Variaveis de Ambiente no GitLab CI/CD
5.  **Passo 3: Criacao do Pipeline de CI/CD (`.gitlab-ci.yml`)**
    *   Definicao dos Estagios (Stages)
    *   Estagio de Build
    *   Estagio de Teste
    *   Estagio de Deploy para Homologacao
    *   Estagio de Deploy para Producao
6.  **Passo 4: Entendendo o Arquivo `.gitlab-ci.yml` Completo**
7.  **Passo 5: Executando o Pipeline**

---

### 1. Visao Geral do Fluxo

O pipeline sera configurado da seguinte forma:

*   **Push no branch `develop`**: Aciona o pipeline para build, teste e deploy automatico no ambiente de **homologacao**.
*   **Merge no branch `main`**: Aciona o pipeline para build, teste e, apos uma aprovacao manual, deploy no ambiente de **producao**.

Isso garante que todo codigo novo seja testado em um ambiente seguro (homologacao) antes de ser promovido para o ambiente de producao.

### 2. Pre-requisitos

*   Conta na AWS com permissoes para criar instancias EC2.
*   Conta no GitLab.
*   Projeto Java (baseado em Maven) versionado com Git.
*   Conhecimento basico de Git, Linux e SSH.

---

### 3. Passo 1: Configuracao do Ambiente na AWS

#### 3.1. Criacao de Chave SSH

Para acessar as instancias EC2 de forma segura, vamos criar um par de chaves SSH.

1.  **No seu terminal local (Linux/macOS) ou Git Bash (Windows):**
    ```bash
    ssh-keygen -t rsa -b 4096 -C "gitlab_ci_cd_key" -f ~/.ssh/gitlab_ci_cd_key
    ```
    *   Isso cria dois arquivos: `gitlab_ci_cd_key` (chave privada) e `gitlab_ci_cd_key.pub` (chave pública).
    *   **NaO** defina uma senha para a chave, pois o GitLab Runner precisara usa-la de forma automatizada.

2.  **Guarde a chave privada (`gitlab_ci_cd_key`)**, pois voce a salvara como uma variavel no GitLab mais tarde.

#### 3.2. Criacao de Instancias EC2

Vamos criar duas instancias, uma para cada ambiente.

1.  **Acesse o Console da AWS** e navegue ate o servico **EC2**.
2.  Clique em **"Launch instances"**.
3.  **Configuracoes:**
    *   **Name:** `homolog-instance` (e depois `prod-instance` para a segunda).
    *   **Application and OS Images:** Selecione uma AMI (Amazon Machine Image) como **Ubuntu** ou **Amazon Linux**.
    *   **Instance type:** `t2.micro` (ou outra de sua preferencia, inclusa no Free Tier).
    *   **Key pair (login):**
        *   Clique em **"Create new key pair"**.
        *   **Key pair name:** `aws-key-pair`
        *   **Key pair type:** `RSA`
        *   **Private key file format:** `.pem`
        *   Clique em **"Create key pair"** e salve o arquivo `.pem` em um local seguro. Ele sera usado para acesso manual a instancia.
    *   **Network settings (Security Group):**
        *   Marque **"Allow SSH traffic from"** e selecione **"My IP"** por enquanto (vamos ajustar depois).
        *   Marque **"Allow HTTP traffic from the internet"**.
4.  **Advanced details:**
    *   Expanda a secao **"Advanced details"**.
    *   No campo **"User data"**, cole o script abaixo para instalar o Java na inicializacao da instancia:
        ```bash
        #!/bin/bash
        sudo apt update
        sudo apt install -y openjdk-17-jdk
        ```
        *Se estiver usando Amazon Linux, o script e diferente:*
        ```bash
        #!/bin/bash
        sudo yum update -y
        sudo yum install -y java-17-amazon-corretto
        ```
5.  Clique em **"Launch instance"**.
6.  **Repita o processo** para criar a segunda instancia, nomeando-a como `prod-instance`. Voce pode usar o mesmo par de chaves (`aws-key-pair`).

#### 3.3. Configuracao de Security Groups

Para permitir que o GitLab se conecte via SSH, voce precisa liberar o acesso.

1.  No painel do EC2, va em **"Security Groups"**.
2.  Selecione o grupo associado as suas instancias.
3.  Va na aba **"Inbound rules"** e clique em **"Edit inbound rules"**.
4.  Adicione uma nova regra:
    *   **Type:** `SSH`
    *   **Source:** `Anywhere` (0.0.0.0/0)
    *   **Atencao:** Liberar o acesso SSH para `Anywhere` e uma pratica de seguranca **ruim** para producao. O ideal e restringir aos IPs do GitLab. No entanto, para este tutorial, usaremos `Anywhere` pela simplicidade.
5.  Salve as regras.

---

### 4. Passo 2: Configuracao do Projeto no GitLab

#### 4.1. Adicionando o Projeto ao GitLab

Se o seu projeto ainda nao esta no GitLab, crie um novo projeto e envie seu codigo para ele.

```bash
# Clone o projeto (se necessario) e entre na pasta
git clone <url_do_seu_projeto_no_gitlab>
cd <nome_do_projeto>

# Adicione o remote do GitLab e envie o codigo
git remote add gitlab <url_do_seu_projeto_no_gitlab>
git push -u gitlab --all
git push -u gitlab --tags
```

#### 4.2. Configurando Variaveis de Ambiente no GitLab CI/CD

Para que o GitLab possa se conectar a AWS, precisamos salvar nossas credenciais de forma segura.

1.  No seu projeto GitLab, navegue ate **"Settings" > "CI/CD"**.
2.  Expanda a secao **"Variables"** e clique em **"Add variable"**.

Adicione as seguintes variaveis:

*   **`SSH_PRIVATE_KEY`**:
    *   **Key:** `SSH_PRIVATE_KEY`
    *   **Value:** Cole o conteúdo da sua **chave privada** (`~/.ssh/gitlab_ci_cd_key`).
    *   **Type:** `File`
    *   **Protect variable:** Marcado (se os branches `main` e `develop` forem protegidos).
    *   **Mask variable:** Marcado.

*   **`HOMOLOG_SERVER_IP`**:
    *   **Key:** `HOMOLOG_SERVER_IP`
    *   **Value:** O endereco IP público da sua `homolog-instance`.
    *   **Type:** `Variable`
    *   **Protect variable:** Marcado.

*   **`PROD_SERVER_IP`**:
    *   **Key:** `PROD_SERVER_IP`
    *   **Value:** O endereco IP público da sua `prod-instance`.
    *   **Type:** `Variable`
    *   **Protect variable:** Marcado.

*   **`SERVER_USER`**:
    *   **Key:** `SERVER_USER`
    *   **Value:** O usuario padrao da sua instancia EC2 (ex: `ubuntu` para Ubuntu, `ec2-user` para Amazon Linux).
    *   **Type:** `Variable`

As variaveis do tipo `File` sao tratadas como arquivos temporarios pelo GitLab Runner, o que e ideal para chaves SSH.

---

### 5. Passo 3: Criacao do Pipeline de CI/CD (`.gitlab-ci.yml`)

Na raiz do seu projeto, crie um arquivo chamado `.gitlab-ci.yml`. Este arquivo define todo o pipeline.

#### 5.1. Definicao dos Estagios (Stages)

Primeiro, definimos os estagios do nosso pipeline.

```yaml
stages:
  - build
  - test
  - deploy_homolog
  - deploy_prod
```

#### 5.2. Estagio de Build

Este estagio compila o codigo e cria o artefato `.jar`.

```yaml
build:
  stage: build
  image: maven:3.8.5-openjdk-17 # Imagem Docker com Maven e Java 17
  script:
    - mvn package -DskipTests # Pula os testes, pois teremos um estagio dedicado
  artifacts:
    paths:
      - Entrega 2/CalculatorPlusProject/target/*.jar # Caminho para o JAR gerado
    expire_in: 1 hour # O artefato sera armazenado por 1 hora
```

*   `image`: Define a imagem Docker que sera usada para executar o job.
*   `script`: Os comandos a serem executados.
*   `artifacts`: Define quais arquivos ou pastas devem ser salvos e passados para os proximos estagios.

#### 5.3. Estagio de Teste

Este estagio executa os testes unitarios.

```yaml
test:
  stage: test
  image: maven:3.8.5-openjdk-17
  script:
    - mvn test
```

#### 5.4. Estagio de Deploy para Homologacao

Este estagio envia o artefato para a instancia de homologacao e reinicia a aplicacao.

```yaml
deploy_homolog:
  stage: deploy_homolog
  image: alpine:latest # Uma imagem leve com ferramentas de SSH
  before_script:
    - apk add --no-cache openssh-client # Instala o cliente SSH
    - eval $(ssh-agent -s)
    - echo "$SSH_PRIVATE_KEY" | tr -d '\r' | ssh-add -
    - mkdir -p ~/.ssh
    - chmod 700 ~/.ssh
    - ssh-keyscan $HOMOLOG_SERVER_IP >> ~/.ssh/known_hosts
    - chmod 644 ~/.ssh/known_hosts
  script:
    - scp -o StrictHostKeyChecking=no "Entrega 2/CalculatorPlusProject/target/*.jar" ${SERVER_USER}@${HOMOLOG_SERVER_IP}:/home/${SERVER_USER}/app.jar
    - ssh -o StrictHostKeyChecking=no ${SERVER_USER}@${HOMOLOG_SERVER_IP} "
        PID=\$(lsof -t -i:8080) &&
        if [ -n \"$PID\" ]; then kill -9 $PID; fi &&
        nohup java -jar /home/${SERVER_USER}/app.jar > /home/${SERVER_USER}/app.log 2>&1 &
      "
  environment:
    name: homolog
    url: http://$HOMOLOG_SERVER_IP:8080
  rules:
    - if: '$CI_COMMIT_BRANCH == "develop"' # Executa apenas no branch develop
```

*   `before_script`: Prepara o ambiente para a conexao SSH.
*   `script`:
    1.  `scp`: Copia o arquivo `.jar` para a instancia EC2.
    2.  `ssh`: Conecta-se a instancia e executa comandos:
        *   Encontra e mata o processo Java que esta rodando na porta 8080 (se houver).
        *   Inicia a nova versao da aplicacao em background com `nohup`.
*   `environment`: Define um ambiente no GitLab, facilitando o rastreamento.
*   `rules`: Define quando este job deve ser executado.

#### 5.5. Estagio de Deploy para Producao

Este estagio e semelhante ao de homologacao, mas com duas diferencas importantes:

1.  **Executa apenas no branch `main`**.
2.  **Requer aprovacao manual** (`when: manual`).

```yaml
deploy_prod:
  stage: deploy_prod
  image: alpine:latest
  before_script:
    - apk add --no-cache openssh-client
    - eval $(ssh-agent -s)
    - echo "$SSH_PRIVATE_KEY" | tr -d '\r' | ssh-add -
    - mkdir -p ~/.ssh
    - chmod 700 ~/.ssh
    - ssh-keyscan $PROD_SERVER_IP >> ~/.ssh/known_hosts
    - chmod 644 ~/.ssh/known_hosts
  script:
    - scp -o StrictHostKeyChecking=no "Entrega 2/CalculatorPlusProject/target/*.jar" ${SERVER_USER}@${PROD_SERVER_IP}:/home/${SERVER_USER}/app.jar
    - ssh -o StrictHostKeyChecking=no ${SERVER_USER}@${PROD_SERVER_IP} "
        echo 'Deploying to Production...' &&
        PID=\$(lsof -t -i:8080) &&
        if [ -n \"$PID\" ]; then 
          echo 'Killing existing process...' &&
          kill -9 $PID; 
        fi &&
        echo 'Starting new application...' &&
        nohup java -jar /home/${SERVER_USER}/app.jar > /home/${SERVER_USER}/app.log 2>&1 &
        echo 'Deployment to Production finished.'
      "
  environment:
    name: production
    url: http://$PROD_SERVER_IP:8080
  rules:
    - if: '$CI_COMMIT_BRANCH == "main"'
      when: manual # O deploy para producao so ocorre apos um clique manual no GitLab
```

---

### 6. O Arquivo `.gitlab-ci.yml` Completo

Aqui esta o arquivo completo para referencia. Salve-o na raiz do seu projeto.

```yaml
stages:
  - build
  - test
  - deploy_homolog
  - deploy_prod

build:
  stage: build
  image: maven:3.8.5-openjdk-17
  script:
    - mvn -f "Entrega 2/CalculatorPlusProject/pom.xml" package -DskipTests
  artifacts:
    paths:
      - "Entrega 2/CalculatorPlusProject/target/*.jar"
    expire_in: 1 hour

test:
  stage: test
  image: maven:3.8.5-openjdk-17
  script:
    - mvn -f "Entrega 2/CalculatorPlusProject/pom.xml" test

deploy_homolog:
  stage: deploy_homolog
  image: alpine:latest
  before_script:
    - apk add --no-cache openssh-client
    - eval $(ssh-agent -s)
    - echo "$SSH_PRIVATE_KEY" | tr -d '\r' | ssh-add -
    - mkdir -p ~/.ssh
    - chmod 700 ~/.ssh
    - ssh-keyscan $HOMOLOG_SERVER_IP >> ~/.ssh/known_hosts
    - chmod 644 ~/.ssh/known_hosts
  script:
    - scp -o StrictHostKeyChecking=no "Entrega 2/CalculatorPlusProject/target/*.jar" ${SERVER_USER}@${HOMOLOG_SERVER_IP}:/home/${SERVER_USER}/app.jar
    - ssh -o StrictHostKeyChecking=no ${SERVER_USER}@${HOMOLOG_SERVER_IP} "
        echo 'Deploying to Homolog...' &&
        PID=\$(lsof -t -i:8080) &&
        if [ -n \"$PID\" ]; then 
          echo 'Killing existing process...' &&
          kill -9 $PID; 
        fi &&
        echo 'Starting new application...' &&
        nohup java -jar /home/${SERVER_USER}/app.jar > /home/${SERVER_USER}/app.log 2>&1 &
        echo 'Deployment to Homolog finished.'
      "
  environment:
    name: homolog
    url: http://$HOMOLOG_SERVER_IP:8080
  rules:
    - if: '$CI_COMMIT_BRANCH == "develop"'

deploy_prod:
  stage: deploy_prod
  image: alpine:latest
  before_script:
    - apk add --no-cache openssh-client
    - eval $(ssh-agent -s)
    - echo "$SSH_PRIVATE_KEY" | tr -d '\r' | ssh-add -
    - mkdir -p ~/.ssh
    - chmod 700 ~/.ssh
    - ssh-keyscan $PROD_SERVER_IP >> ~/.ssh/known_hosts
    - chmod 644 ~/.ssh/known_hosts
  script:
    - scp -o StrictHostKeyChecking=no "Entrega 2/CalculatorPlusProject/target/*.jar" ${SERVER_USER}@${PROD_SERVER_IP}:/home/${SERVER_USER}/app.jar
    - ssh -o StrictHostKeyChecking=no ${SERVER_USER}@${PROD_SERVER_IP} "
        echo 'Deploying to Production...' &&
        PID=\$(lsof -t -i:8080) &&
        if [ -n \"$PID\" ]; then 
          echo 'Killing existing process...' &&
          kill -9 $PID; 
        fi &&
        echo 'Starting new application...' &&
        nohup java -jar /home/${SERVER_USER}/app.jar > /home/${SERVER_USER}/app.log 2>&1 &
        echo 'Deployment to Production finished.'
      "
  environment:
    name: production
    url: http://$PROD_SERVER_IP:8080
  rules:
    - if: '$CI_COMMIT_BRANCH == "main"'
      when: manual
```

---

### 7. Passo 5: Executando o Pipeline

1.  **Envie o arquivo `.gitlab-ci.yml` para o seu repositorio:**
    ```bash
    git add .gitlab-ci.yml
    git commit -m "feat: adiciona pipeline de CI/CD"
git push gitlab develop
    ```

2.  **Acesse o GitLab** e va em **"CI/CD" > "Pipelines"**. Voce vera seu primeiro pipeline em execucao. Ele passara pelos estagios `build`, `test` e `deploy_homolog`.

3.  **Verifique a aplicacao em homologacao** acessando `http://<IP_DA_INSTANCIA_HOMOLOG>:8080`.

4.  **Para fazer deploy em producao:**
    *   Crie um merge request do branch `develop` para o `main`.
    *   Apos o merge, um novo pipeline sera iniciado para o branch `main`.
    *   O pipeline ira parar no estagio `deploy_prod`, aguardando sua aprovacao.
    *   Clique no icone de "play" (▶️) ao lado do job `deploy_prod` para iniciar o deploy em producao.

Parabens! Voce acaba de configurar um pipeline de CI/CD completo e profissional para o seu projeto......
