FROM rabbitmq:3.12-management

# 设置时区
ENV TZ=Asia/Shanghai

# 下载并安装延时队列插件
RUN apt-get update && apt-get install -y curl && \
    curl -L -o /plugins/rabbitmq_delayed_message_exchange-3.12.0.ez \
    https://github.com/rabbitmq/rabbitmq-delayed-message-exchange/releases/download/v3.12.0/rabbitmq_delayed_message_exchange-3.12.0.ez && \
    rabbitmq-plugins enable --offline rabbitmq_delayed_message_exchange && \
    apt-get clean && rm -rf /var/lib/apt/lists/*

# 启用管理插件和延时队列插件
RUN rabbitmq-plugins enable --offline rabbitmq_management rabbitmq_delayed_message_exchange

EXPOSE 5672 15672

