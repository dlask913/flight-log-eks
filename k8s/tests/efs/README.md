# EFS 연결 검증

서로 다른 노드의 Pod 2개에서 EFS 파일을 공유하고, Pod를 재생성해도 데이터가 유지되는지 확인합니다.

## 구성

- `resources.yaml`: 테스트 전용 Namespace, StorageClass, PVC, Deployment
- `efs-validation` 네임스페이스와 `flight-record-efs-validation` StorageClass를 사용합니다. 같은 이름의 기존 리소스가 있으면 먼저 용도를 확인하세요.
- 기존 EFS에 테스트용 Access Point와 `/efs-validation` 아래 고유 디렉터리를 생성합니다.
- `ReadWriteMany`로 공유하고 TLS로 마운트합니다. 컨테이너는 UID/GID 1000으로 실행합니다.
- Pod를 서로 다른 노드에 배치하므로 Ready 상태인 Linux 노드가 2대 이상 필요합니다.
- PVC의 `1Gi`는 EFS 용량 상한이 아닙니다. 기존 EFS의 저장·I/O 사용량에 따른 요금이 적용되므로 검증 후 정리합니다.

## 적용

프로젝트 루트의 PowerShell에서 실행합니다. Terraform과 동일한 AWS 계정·프로필을 사용하고, EFS CSI Driver 및 Pod Identity Agent가 준비되어 있어야 합니다.

```powershell
$clusterName = terraform -chdir=terraform output -raw eks_cluster_name
$awsRegion = terraform -chdir=terraform output -raw region
aws eks update-kubeconfig --region $awsRegion --name $clusterName
kubectl config current-context
kubectl get nodes
```

대상 클러스터가 맞는지 확인한 뒤 EFS ID를 치환합니다. 원본 YAML의 `EFS_FILE_SYSTEM_ID`를 그대로 적용하지 않습니다.

```powershell
$efsId = terraform -chdir=terraform output -raw efs_file_system_id
if ($LASTEXITCODE -ne 0 -or $efsId -notmatch '^fs-[0-9a-f]+$') {
    throw 'Terraform EFS output을 확인하세요.'
}
$manifestPath = Join-Path ([System.IO.Path]::GetTempPath()) 'flight-record-efs-validation.yaml'
$template = Get-Content -LiteralPath k8s/tests/efs/resources.yaml -Raw
[System.IO.File]::WriteAllText($manifestPath, $template.Replace('EFS_FILE_SYSTEM_ID', $efsId))
kubectl apply -f $manifestPath
kubectl rollout status deployment/efs-validation -n efs-validation --timeout=120s
kubectl get pvc,pods -n efs-validation -o wide
```

PVC가 `Bound`, Pod 2개가 `Running`이고 각각 다른 노드에 배치되어야 합니다. 오류가 있으면 다음 단계로 넘어가지 않습니다.

## 공유 및 데이터 유지 확인

같은 PowerShell 세션에서 실행합니다.

```powershell
$podList = kubectl get pods -n efs-validation -l app=efs-validation -o json | ConvertFrom-Json
$writerPod = $podList.items[0].metadata.name
$readerPod = $podList.items[1].metadata.name

kubectl exec -n efs-validation $writerPod -- sh -c 'echo efs-validation-ok > /data/check.txt && sync'
kubectl exec -n efs-validation $readerPod -- cat /data/check.txt
```

다른 노드의 Pod에서 `efs-validation-ok`가 출력되면 공유가 확인됩니다. 파일을 쓴 Pod를 재생성합니다.

```powershell
kubectl delete pod $writerPod -n efs-validation
kubectl rollout status deployment/efs-validation -n efs-validation --timeout=120s
$podList = kubectl get pods -n efs-validation -l app=efs-validation -o json | ConvertFrom-Json
$recreatedPod = ($podList.items | Where-Object { $_.metadata.name -ne $readerPod }).metadata.name
kubectl exec -n efs-validation $recreatedPod -- cat /data/check.txt
```

새 Pod에서도 같은 내용이 출력되면 데이터 유지가 확인됩니다. 이 검증은 Pod 재생성에 대한 것이며, 노드·AZ 장애 시험은 아닙니다.

## 정리

테스트 파일을 지운 뒤 테스트 리소스만 삭제합니다. 각 명령이 성공한 것을 확인하며 진행합니다.

```powershell
kubectl exec -n efs-validation $recreatedPod -- rm /data/check.txt
$pvName = kubectl get pvc shared-files -n efs-validation -o jsonpath='{.spec.volumeName}'
kubectl delete deployment efs-validation -n efs-validation
kubectl delete pvc shared-files -n efs-validation
kubectl wait --for=delete "pv/$pvName" --timeout=120s
kubectl delete storageclass flight-record-efs-validation
kubectl delete namespace efs-validation
```

`reclaimPolicy: Delete`에 따라 테스트 PV와 Access Point를 회수합니다. 기존 EFS 파일 시스템은 유지되며, Access Point가 사용하던 빈 디렉터리는 남을 수 있습니다. 실제 Media 서비스의 데이터 보존 정책은 별도로 결정해야 합니다.

문제가 있으면 `kubectl describe pvc shared-files -n efs-validation`과 `kubectl get events -n efs-validation --sort-by=.metadata.creationTimestamp`를 먼저 확인합니다. 운영 시에는 CSI 로그와 EFS CloudWatch 지표를 함께 확인합니다.

## 참고

- [EFS CSI 동적 프로비저닝 예제](https://github.com/kubernetes-sigs/aws-efs-csi-driver/tree/master/examples/kubernetes/efs/dynamic_provisioning)
- [Amazon EFS 요금](https://aws.amazon.com/efs/pricing/)
