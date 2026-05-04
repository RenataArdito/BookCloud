# Projeto Integrador – Cloud Developing 2025/1
# BookCloud
> CRUD simples + API Gateway + Lambda /report + RDS

## Sobre o Projeto
O BookCloud é uma plataforma digital desenvolvida com o objetivo de conectar leitores, escritores e entusiastas da literatura em um único ambiente.

A aplicação permite que usuários explorem livros, publiquem conteúdos, interajam com outros leitores e compartilhem experiências através de avaliações e comentários.

O projeto foi pensado como uma solução moderna de **auto publicação e engajamento literário**, promovendo a troca de conhecimento e incentivando a leitura.

---

## Objetivo
Criar uma plataforma acessível e interativa para:
- Comunidade de Leitura de livros digitais
- Publicação de conteúdos
- Interação entre usuários
- Avaliações e reviews
- Compartilhamento em redes sociais

---

## Funcionalidades

- Visualização de livros
- Publicação de posts
- Comentários em posts
- Sistema de avaliações
- Exploração de conteúdos
- Interface amigável e intuitiva

---

## Tecnologias Utilizadas

### Backend
- Java / Spring Boot
- API REST

### Frontend
- HTML
- CSS
- JavaScript

### Banco de Dados
- PostgreSQL / MySQL
- SupaBase

### Outros
- Git & GitHub

---

## Arquitetura

O projeto segue o padrão **MVC (Model-View-Controller)**:

- **Model** → Representação dos dados
- **View** → Interface com o usuário
- **Controller** → Regras de negócio e controle de fluxo

---

## Estrutura do Projeto
```src/
 ├── controller/
 ├── model/
 ├── repository/
 ├── service/
 └── resources/
 ```

---

## Como Executar o Projeto 
(Etapa que foi utilizada durante a matéria universitária)

```bash
# Clone o repositório
git clone https://github.com/RenataArdito/BookCloud.git

# Acesse a pasta
cd BookCloud

# Execute o projeto (exemplo com Spring Boot)
./mvnw spring-boot:run
```

**Autoras**:

1. 10418084 - Andrea Cecilia Garcia - Aws Academy
2. 10419181 - Caroline Begiato Cabral - Front-end, documentação
3. 10418069 - Mariana Okamoto - Aws Academy
4. 10417520 - Renata Freire Ardito - Back-end, documentação

## Visão geral
Optamos pelo universo dos livros porque não há nada como mergulhar em novas narrativas e viajar sem sair do lugar. Imagine sua própria estante virtual, disponível e sustentada pela segurança e escalabilidade da AWS. Inspirado no Skoob, nosso sistema CRUD na AWS permite:

 - Inserir livros com título, editora, número de páginas e gênero.

 - Navegar entre os livros no catálogo.

 - Atualizar o status conforme avança na leitura, como lido ou se ainda quer ler.

 - Remover da lista títulos que não fazem mais sentido pra você.


## Arquitetura

| Camada  |            Serviço            |                   Descrição                   |
|---------|-------------------------------|-----------------------------------------------|
| Backend | EC2 + Docker                  | Spring Boot                                   |
| Banco   | Amazon RDS                    | PostgreSQL                                    |
| Gateway | Amazon API Gateway            | Rotas CRUD → ECS · `/report` → Lambda         |
| Função  | AWS Lambda                    | Consome a API gateway, gera estatísticas JSON |
