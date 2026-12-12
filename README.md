
# Sistema de Gestión de Órdenes — Argo Rollouts

![Java](https://img.shields.io/badge/Java-17-orange)
![Docker](https://img.shields.io/badge/Docker-Containerization-blue)
![Kubernetes](https://img.shields.io/badge/Kubernetes-Orchestration-326CE5)
![Argo Rollouts](https://img.shields.io/badge/Argo_Rollouts-Progressive_Delivery-orange)
![Status](https://img.shields.io/badge/Status-Completed-success)

## 1. Descripción del proyecto

Proyecto académico desarrollado para la asignatura de Procesos de Software de la carrera de Ingeniería de Software.

La solución implementa mecanismos de despliegue progresivo mediante Argo Rollouts sobre Kubernetes, utilizando un Sistema de Gestión de Órdenes desarrollado en Java.

Se aplican las estrategias Canary y Blue Green para gestionar la liberación controlada de nuevas versiones, incorporar mecanismos de validación manual y recuperar una versión estable ante fallos funcionales.

## 2. Objetivos

### Objetivo general

Implementar y validar mecanismos de despliegue progresivo utilizando Argo Rollouts en Kubernetes.

### Objetivos específicos

- Utilizar el recurso personalizado Rollout.
- Implementar Canary con incrementos del 20%.
- Configurar pausas temporizadas y aprobaciones manuales.
- Construir imágenes Docker diferenciadas.
- Simular un fallo funcional y ejecutar un rollback.
- Implementar Blue Green mediante servicios Active y Preview.
- Validar experimentalmente el comportamiento de ambas estrategias.

## 3. Tecnologías utilizadas

| Tecnología | Propósito |
|---|---|
| Java 17 | Desarrollo de la aplicación |
| Maven | Compilación y gestión de dependencias |
| Docker | Construcción de imágenes de contenedor |
| Kubernetes | Orquestación de contenedores |
| Minikube | Clúster local de Kubernetes |
| Argo Rollouts v1.11.0 | Despliegues progresivos |
| Git y GitHub | Control de versiones |
| Curl y BusyBox | Validación HTTP |

## 4. Arquitectura

```mermaid
flowchart TD
    A[Codigo fuente Java] --> B[Maven]
    B --> C[Imagenes Docker]
    C --> D[Minikube / Kubernetes]
    E[Argo Rollouts Controller] --> F[Rollout Canary]
    E --> G[Rollout Blue Green]
    D --> F
    D --> G
    F --> H[Service Canary]
    H --> I[Pods v1 y v2]
    G --> J[Active Service]
    G --> K[Preview Service]
    J --> L[Version estable]
    K --> M[Nueva version]
```

Argo Rollouts administra los ReplicaSets y las transiciones entre versiones, mientras que Kubernetes mantiene la ejecución de los pods y proporciona los servicios de red.

## 5. Versionamiento de la aplicación

| Git Tag | Imagen Docker | Descripción |
|---|---|---|
| v1.0.0 | order-management:v1 | Versión inicial con interfaz azul |
| v2.0.0 | order-management:v2 | Interfaz verde y contador de órdenes |
| v3.0.0-faulty | order-management:v3-faulty | Versión con fallo funcional intencional |

### Estrategia de branching

- `main`: rama principal del proyecto.
- `feature/progressive-delivery`: implementación funcional de los despliegues progresivos.
- `test/rollback-simulation`: código utilizado exclusivamente para simular un fallo.

La rama de simulación no debe fusionarse con main, debido a que contiene un error introducido intencionalmente.

## 6. Endpoints de la aplicación

| Endpoint | Descripción |
|---|---|
| `/` | Interfaz web |
| `/version` | Identificador de la versión |
| `/health` | Estado básico del servidor HTTP |
| `/orders` | Consulta de órdenes registradas |

La cabecera HTTP `X-App-Version` permite identificar la versión que responde a cada solicitud.

## 7. Estructura del proyecto

```text
sistema-gestion-ordenes-argo-rollouts/
├── src/
├── config/
├── scripts/
├── docs/
├── k8s/
│   ├── canary/
│   │   ├── rollout-canary.yaml
│   │   └── service-canary.yaml
│   └── bluegreen/
│       ├── rollout-bluegreen.yaml
│       ├── service-active.yaml
│       └── service-preview.yaml
├── Dockerfile
├── .dockerignore
├── Jenkinsfile
├── pom.xml
└── README.md
```

## 8. Requisitos previos

- Docker Desktop.
- Git.
- Minikube.
- kubectl.
- Plugin kubectl-argo-rollouts.
- Conexión a Internet para descargar las imágenes y componentes iniciales.

Los comandos de reproducción están orientados a Windows CMD.

## 9. Preparación del entorno

### 9.1 Clonar el repositorio

```cmd
git clone https://github.com/DayaPau/sistema-gestion-ordenes-argo-rollouts.git
cd sistema-gestion-ordenes-argo-rollouts
git fetch --all --tags
git switch feature/progressive-delivery
```

### 9.2 Iniciar Kubernetes

```cmd
minikube start -p minikube-docker --driver=docker
kubectl config use-context minikube-docker
kubectl get nodes
```

### 9.3 Instalar Argo Rollouts

```cmd
kubectl create namespace argo-rollouts
```

```cmd
kubectl apply --server-side -k "https://github.com/argoproj/argo-rollouts/manifests/crds?ref=v1.11.0"
```

```cmd
kubectl apply --server-side -n argo-rollouts -f https://github.com/argoproj/argo-rollouts/releases/download/v1.11.0/install.yaml
```

Verificar la instalación:

```cmd
kubectl get pods -n argo-rollouts
kubectl api-resources --api-group=argoproj.io
kubectl wait --for=condition=Established crd/rollouts.argoproj.io --timeout=120s
```

Durante la práctica se detectó una instalación incompleta de las CRD, que fue corregida utilizando Server-Side Apply.

### 9.4 Instalar el complemento CLI en Windows

```cmd
mkdir "%USERPROFILE%\argo-tools"
```

```cmd
curl.exe -fL https://github.com/argoproj/argo-rollouts/releases/download/v1.11.0/kubectl-argo-rollouts-windows-amd64 -o "%USERPROFILE%\argo-tools\kubectl-argo-rollouts.exe"
```

```cmd
set "PATH=%PATH%;%USERPROFILE%\argo-tools"
kubectl argo rollouts version
```

La configuración del PATH es temporal para la sesión actual de CMD.

### 9.5 Crear el namespace de la aplicación

```cmd
kubectl create namespace orders-demo
```

## 10. Construcción de imágenes Docker

Las imágenes se construyen a partir de las etiquetas de Git para mantener la trazabilidad entre código fuente y versión desplegada.

Ejecutar con el directorio de trabajo limpio.

### Versión v1

```cmd
git switch --detach v1.0.0
docker build -t order-management:v1 .
```

### Versión v2

```cmd
git switch --detach v2.0.0
docker build -t order-management:v2 .
```

### Versión defectuosa

```cmd
git switch --detach v3.0.0-faulty
docker build -t order-management:v3-faulty .
```

Regresar a la rama funcional:

```cmd
git switch feature/progressive-delivery
docker images order-management
```

### Cargar imágenes en Minikube

```cmd
minikube -p minikube-docker image load --daemon order-management:v1
minikube -p minikube-docker image load --daemon order-management:v2
minikube -p minikube-docker image load --daemon order-management:v3-faulty
```

Verificar:

```cmd
minikube -p minikube-docker image ls | findstr order-management
```

Los manifiestos utilizan `imagePullPolicy: Never`, debido a que las imágenes se encuentran almacenadas localmente en Minikube.

## 11. Estrategia Canary

Canary permite introducir gradualmente una nueva versión de la aplicación, limitando su exposición inicial.

### Configuración

- Cinco réplicas.
- Incrementos del 20%.
- Pausas temporizadas de 60 segundos.
- Pausas indefinidas para aprobación manual.
- maxSurge: 1.
- maxUnavailable: 0.
- Readiness Probe.
- Liveness Probe.

### Distribución objetivo de réplicas

| Canary | Pods v1 | Pods v2 |
|---|---:|---:|
| 0% | 5 | 0 |
| 20% | 4 | 1 |
| 40% | 3 | 2 |
| 60% | 2 | 3 |
| 80% | 1 | 4 |
| 100% | 0 | 5 |

### 11.1 Despliegue inicial

```cmd
kubectl apply -f k8s/canary/
```

```cmd
kubectl argo rollouts get rollout orders-canary -n orders-demo
```

Verificar que v1 se encuentre en estado Healthy antes de iniciar la actualización.

### 11.2 Actualizar a v2

```cmd
kubectl argo rollouts set image orders-canary order-management=order-management:v2 -n orders-demo
```

### 11.3 Monitorear el despliegue

```cmd
kubectl argo rollouts get rollout orders-canary -n orders-demo --watch
```

### 11.4 Promoción manual

```cmd
kubectl argo rollouts promote orders-canary -n orders-demo
```

Repetir la promoción después de validar cada etapa y alcanzar su pausa indefinida.

No utilizar PromoteFull durante esta demostración, ya que omite las etapas pendientes.

### 11.5 Validar la distribución de peticiones

```cmd
kubectl run traffic-test -n orders-demo --rm -i --restart=Never --image=busybox:1.36 -- sh -c "for i in $(seq 1 100); do wget -qO- http://orders-canary-service/version; echo; done | sort | uniq -c"
```

### Resultados obtenidos

| Etapa | Peticiones v1 | Peticiones v2 |
|---|---:|---:|
| Canary al 20% | 85 | 15 |
| Canary al 100% | 0 | 100 |

Se verificaron adicionalmente las etapas del 40%, 60% y 80% mediante la distribución de réplicas y el dashboard de Argo Rollouts.

No se reportan resultados HTTP intermedios cuya etapa de ejecución no pudo confirmarse.

## 12. Simulación de fallo y rollback

Se construyó una tercera versión que mantiene operativo el endpoint `/health`, pero devuelve HTTP 500 al consultar `/orders`.

### 12.1 Desplegar la versión defectuosa

Partiendo de v2 como versión estable:

```cmd
kubectl argo rollouts set image orders-canary order-management=order-management:v3-faulty -n orders-demo
```

```cmd
kubectl argo rollouts get rollout orders-canary -n orders-demo
```

Mantener la versión defectuosa en la etapa del 20%, sin realizar promociones adicionales.

### 12.2 Detectar el fallo

```cmd
kubectl run traffic-errors -n orders-demo --rm -i --restart=Never --image=curlimages/curl:8.12.1 -- sh -c "for i in $(seq 1 100); do curl -s -o /dev/null -w '%{http_code}\n' http://orders-canary-service/orders; done | sort | uniq -c"
```

Resultado experimental:

```text
83 200
17 500
```

### 12.3 Abortar el despliegue

```cmd
kubectl argo rollouts abort orders-canary -n orders-demo
```

### 12.4 Restaurar la versión estable

```cmd
kubectl argo rollouts set image orders-canary order-management=order-management:v2 -n orders-demo
```

```cmd
kubectl argo rollouts get rollout orders-canary -n orders-demo
```

### 12.5 Validar la recuperación

Repetir la prueba de las 100 solicitudes al endpoint `/orders`.

Resultado experimental:

```text
100 200
```

### Resultados del rollback

| Indicador | Antes | Después |
|---|---:|---:|
| Peticiones exitosas | 83 | 100 |
| Peticiones fallidas | 17 | 0 |
| Tasa de error observada | 17% | 0% |

El despliegue recuperó el estado Healthy con cinco réplicas de v2 disponibles.

## 13. Estrategia Blue Green

Blue Green mantiene una versión activa y una versión de previsualización, permitiendo validar la nueva versión antes de dirigir hacia ella las solicitudes del servicio activo.

### Configuración

- Dos réplicas por versión.
- Active Service: orders-active.
- Preview Service: orders-preview.
- Promoción automática deshabilitada.
- Retirada diferida de la versión anterior: 60 segundos.

### 13.1 Despliegue inicial

```cmd
kubectl apply -f k8s/bluegreen/
```

```cmd
kubectl argo rollouts get rollout orders-bluegreen -n orders-demo
```

### 13.2 Preparar v2

Una vez que v1 se encuentre saludable:

```cmd
kubectl argo rollouts set image orders-bluegreen order-management=order-management:v2 -n orders-demo
```

### 13.3 Validar ambos servicios

```cmd
kubectl run bg-validator -n orders-demo --restart=Never --image=curlimages/curl:8.12.1 --command -- sleep 3600
```

```cmd
kubectl wait --for=condition=Ready pod/bg-validator -n orders-demo --timeout=120s
```

```cmd
kubectl exec -n orders-demo bg-validator -- curl -sS -i http://orders-active/version
kubectl exec -n orders-demo bg-validator -- curl -sS -i http://orders-preview/version
```

```cmd
kubectl exec -n orders-demo bg-validator -- curl -sS -i http://orders-active/orders
kubectl exec -n orders-demo bg-validator -- curl -sS -i http://orders-preview/orders
```

Antes de la promoción:

- Active Service responde con v1.
- Preview Service responde con v2.
- Ambos servicios responden correctamente a la consulta de órdenes.

### 13.4 Promoción manual

Después de validar v2 y confirmar el estado Paused:

```cmd
kubectl argo rollouts promote orders-bluegreen -n orders-demo
```

### 13.5 Validación posterior

```cmd
kubectl argo rollouts get rollout orders-bluegreen -n orders-demo
```

```cmd
kubectl get svc orders-active orders-preview -n orders-demo -o wide
```

```cmd
kubectl get rs -n orders-demo -l app=orders-bluegreen
```

Repetir las consultas HTTP del apartado 13.3.

### Resultados obtenidos

| Indicador | Antes | Después |
|---|---|---|
| Active Service | v1 | v2 |
| Preview Service | v2 | v2 |
| Consulta de órdenes | HTTP 200 | HTTP 200 |
| Réplicas v1 | 2 | 0 |
| Réplicas v2 | 2 | 2 |

La versión anterior fue retirada después del periodo configurado y el Rollout finalizó en estado Healthy.

Eliminar el pod temporal:

```cmd
kubectl delete pod bg-validator -n orders-demo --ignore-not-found
```

## 14. Acceso a las interfaces

Ejecutar cada comando en una terminal independiente.

### Dashboard de Argo Rollouts

```cmd
kubectl argo rollouts dashboard -n orders-demo
```

URL: http://127.0.0.1:3100/rollouts

### Aplicación Canary

```cmd
kubectl port-forward svc/orders-canary-service 8090:80 -n orders-demo
```

URL: http://localhost:8090

### Blue Green — Active

```cmd
kubectl port-forward svc/orders-active 8091:80 -n orders-demo
```

URL: http://localhost:8091

### Blue Green — Preview

```cmd
kubectl port-forward svc/orders-preview 8092:80 -n orders-demo
```

URL: http://localhost:8092

Nota: después de cambiar una versión, puede ser necesario reiniciar el port-forward, debido a que este puede permanecer asociado a un pod anterior.

Las pruebas de distribución de tráfico deben realizarse directamente contra el Service desde el interior del clúster.

## 15. Comparación de estrategias

| Característica | Canary | Blue Green |
|---|---|---|
| Liberación | Gradual | Cambio del servicio activo |
| Exposición inicial | Parcial | Sin tráfico del servicio activo |
| Validación | Entre incrementos | Antes de la promoción |
| Promoción | Por etapas | Cambio de versión activa |
| Recursos | Menor duplicación habitual | Dos versiones simultáneas |
| Recuperación | Abort y restauración | Reversión a una versión anterior |

## 16. Cumplimiento de requisitos

- [x] Utilizar el recurso Rollout.
- [x] Implementar incrementos Canary del 20%.
- [x] Configurar pausas entre etapas.
- [x] Establecer una duración de pausa.
- [x] Utilizar imágenes diferenciadas.
- [x] Implementar promoción manual.
- [x] Simular un problema y ejecutar rollback.
- [x] Implementar y validar Blue Green.

## 17. Limitaciones

- Canary utiliza la distribución de réplicas para aproximar el porcentaje de tráfico, sin un enrutador especializado.
- La aplicación utiliza almacenamiento en memoria.
- No se garantiza persistencia ni sincronización de datos entre pods.
- Las pruebas HTTP representan muestras experimentales y no una prueba de carga sostenida.
- No se ha demostrado una garantía absoluta de cero interrupciones.
- Las imágenes se almacenan localmente en Minikube.
- Los manifiestos conservan v1 como punto de partida para reproducir el laboratorio. No deben reaplicarse sobre el despliegue final sin considerar el cambio de versión.

## 18. Mejoras futuras

- Integración con Argo CD mediante GitOps.
- Publicación de imágenes en un registro de contenedores.
- Automatización de promociones mediante AnalysisTemplates.
- Integración con Prometheus y Grafana.
- Incorporación de pruebas funcionales automatizadas.
- Implementación de un mecanismo de distribución ponderada de tráfico.
- Persistencia de datos mediante una base de datos externa.

## 19. Conclusiones

La implementación permitió demostrar el funcionamiento de las estrategias Canary y Blue Green utilizando Argo Rollouts en Kubernetes.

Canary facilitó la liberación incremental de nuevas versiones y permitió limitar el impacto de un fallo funcional. El rollback redujo la tasa de errores observada del 17% al 0% en las muestras realizadas.

Blue Green permitió validar una nueva versión de forma independiente antes de cambiar el servicio activo, manteniendo el mismo punto de acceso para los usuarios.

Los resultados evidencian la importancia de combinar estrategias de despliegue progresivo, validaciones funcionales, controles de disponibilidad y mecanismos de recuperación.

## 20. Referencias

- [Documentación oficial de Argo Rollouts](https://argo-rollouts.readthedocs.io/en/stable/)
- [Estrategia Canary](https://argo-rollouts.readthedocs.io/en/stable/features/canary/)
- [Estrategia Blue Green](https://argo-rollouts.readthedocs.io/en/stable/features/bluegreen/)
- [Kubernetes](https://kubernetes.io/docs/)
- [Docker](https://docs.docker.com/)
- [Minikube](https://minikube.sigs.k8s.io/docs/)

## Autora

**Dayana Vallejos**

Ingeniería de Software  
Universidad de Las Américas (UDLA)  
Asignatura: Procesos de Software  
2026
