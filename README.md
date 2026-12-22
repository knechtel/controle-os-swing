# controle-os-java

Versão em **Java Swing** do sistema [desktop-controle-os](../desktop-controle-os) (Python/Tkinter):
cadastro de ordens de serviço com cliente, equipamento, status (pronto, entregue,
devolução, autorizado, garantia) e impressão da OS em PDF (visualizado dentro do app).

## Requisitos

- Java 17+
- Maven 3.8+

## Build e execução

```bash
mvn package
java -jar target/controle-os.jar              # abre a tela de login (login.py)
java -jar target/controle-os.jar --no-login   # abre direto a tela principal (main.py)
```

## Banco de dados

SQLite local em `~/.controle-os/controle_os.db`, criado automaticamente na primeira
vez, junto com as tabelas `users`, `clients` e `equipments`. O caminho é fixo, então o
app abre o mesmo banco rodando pelo terminal ou com duplo clique no `.jar`.

Se esse arquivo ainda não existir e houver um `controle_os.db` no diretório de execução
(o local usado por versões anteriores), ele é copiado para `~/.controle-os/`; o original
não é apagado.

Usuário padrão: login `admin`, senha `admin`.

Só o `admin` pode alterar a senha de usuários já cadastrados; os demais usuários
podem editar o login, mas não a senha. A conta `admin` não pode ser renomeada nem
excluída, e nenhum outro usuário pode usar esse login. Ninguém pode excluir a
própria conta enquanto está logado com ela.

O schema e o hash de senha (SHA-256) são **os mesmos do app Python**, então dá para
usar o mesmo arquivo nas duas versões:

```bash
java -Dcontroleos.db=../desktop-controle-os/controle_os.db -jar target/controle-os.jar
```

O preço usa ponto como separador decimal (`0.00`), como no app Python.

### Dados de exemplo

Para ver os gráficos de faturamento (menu **Relatórios → Gráfico de faturamento no ano**)
de lucro em cascata (**Relatórios → Gráfico de lucro mensal (cascata)**), de pizza
(**Relatórios → Gráfico de pizza do arrecadado por mês**) e de linhas
(**Relatórios → Gráfico de linhas do máximo arrecadado no ano**) com dados, gere OS entregues de exemplo no ano passado e no atual (até hoje):

```bash
mvn package
java -cp target/controle-os.jar com.controleos.tools.DadosExemplo            # gera
java -cp target/controle-os.jar com.controleos.tools.DadosExemplo --remover  # apaga
```

Os clientes de exemplo têm e-mail terminado em `@exemplo.com`; `--remover` apaga só eles
(e os equipamentos deles).

## Estrutura

| Python                        | Java                                              |
|-------------------------------|---------------------------------------------------|
| `login.py`                    | `ui/LoginFrame.java`                              |
| `main.py`                     | `ui/MainFrame.java` + `Main.java`                 |
| `screen.py`                   | `ui/ScreenUtil.java`                              |
| `database.py`                 | `db/Database.java`                                |
| `model/client.py`, `equipment.py` | `model/Client.java`, `model/Equipment.java`   |
| `service/*_service.py`        | `service/*Service.java`                           |



<p align="center">
  <img src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEg4U4avl0mh4SZqLqQZ-Okuq60F2iUezE6otc-J9QPQMBBxyngmTr7KzdruRCf893_WjnDw9bAjX4NGqpEmuaCU87LEtxcXviKyMh66wVv7fGfKx4ma8f2lml7tZ2-OZvbRjvvU7lLO91bgf3N7nmFtzlqEe9M7jsd34hjUxNQQST1cv2r0jwMyNSs6-ztt/s1920/screenshot-2026-12-19_11-46-59.png" alt="Screenshot" width="800">
</p>


![Captura de tela do projeto](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjbxqnJ0mgM7Iq2CJR0coVaFIJfnn_FL44XRVdbjgAxTjYhCbsufeT73dLNuS3l87xLEi9_UEjCcG97eld13uTHHv9kVIvC9goBkrk6ht6POKWI_95K7qIGIV_3dNUdaYD9Se5FCBowsPnxCeRYqOuuyfQbCI5fywjWbPDIFhEqCc5jiA1rE-FgVYcDvq4w/s1920/screenshot-2026-12-20_16-26-22.png "Screenshot de 20/12/2026")
