#include "Tragamonedas.h"
#include "Components/PointLightComponent.h"
#include "Components/StaticMeshComponent.h"
#include "Components/TextRenderComponent.h"
#include "Engine/Engine.h"
#include "Engine/World.h"
#include "GameFramework/Pawn.h"
#include "GameFramework/PlayerController.h"
#include "HAL/IConsoleManager.h"
#include "InputCoreTypes.h"
#include "Kismet/GameplayStatics.h"

static TAutoConsoleVariable<int32> CVarSolas(TEXT("vegas.SlotsSolas"), 0, TEXT("1 = las maquinitas juegan solas (para grabar video)"));
int32 ATragamonedas::Creditos = 100;

// Orden de la tira: 7, BAR, CHERRY, BAR3, BELL, BAR2, LEMON, DIAMOND. Pesos (suman 23): con esta tabla la máquina devuelve 91.6 % de lo apostado.
static const int32 Peso[8] = {1, 4, 4, 2, 3, 3, 5, 1};
static const int32 Triple[8] = {500, 20, 15, 100, 40, 30, 8, 1000};

int32 ATragamonedas::Pago(int32 A, int32 B, int32 C)
{
	if (A == B && B == C) return Triple[A];
	auto EsBar = [](int32 s) { return s == 1 || s == 3 || s == 5; };
	if (EsBar(A) && EsBar(B) && EsBar(C)) return 3;
	return ((A == 2) + (B == 2) + (C == 2)) == 2 ? 2 : 0;
}

ATragamonedas::ATragamonedas()
{
	PrimaryActorTick.bCanEverTick = true;
	Raiz = CreateDefaultSubobject<USceneComponent>(TEXT("Raiz")); RootComponent = Raiz;
	const TCHAR* N[3] = {TEXT("Rodillo0"), TEXT("Rodillo1"), TEXT("Rodillo2")}; const float X[3] = {-26.6f, -7.2f, 12.2f};     // salas.py: RODILLO
	TObjectPtr<UStaticMeshComponent>* R[3] = {&Rodillo0, &Rodillo1, &Rodillo2};
	for (int32 i = 0; i < 3; i++)
	{
		UStaticMeshComponent* C = CreateDefaultSubobject<UStaticMeshComponent>(N[i]); *R[i] = C; C->SetupAttachment(Raiz); C->SetMobility(EComponentMobility::Movable);
		C->SetRelativeLocation(FVector(X[i], -10.3f, 106.2f)); C->SetCollisionEnabled(ECollisionEnabled::NoCollision);
	}
	Letrero = CreateDefaultSubobject<UTextRenderComponent>(TEXT("Letrero")); Letrero->SetupAttachment(Raiz); Letrero->SetRelativeLocation(FVector(-7.f, 6.f, 129.5f)); Letrero->SetRelativeRotation(FRotator(16.f, 90.f, 0.f));
	Letrero->SetWorldSize(4.2f); Letrero->SetHorizontalAlignment(EHTA_Center); Letrero->SetVerticalAlignment(EVRTA_TextCenter); Letrero->SetTextRenderColor(FColor(255, 60, 20)); Letrero->SetText(FText::GetEmpty());
	Luz = CreateDefaultSubobject<UPointLightComponent>(TEXT("Luz")); Luz->SetupAttachment(Raiz); Luz->SetRelativeLocation(FVector(-7.f, 40.f, 150.f)); Luz->SetIntensity(0.f); Luz->SetLightColor(FLinearColor(1.f, .7f, .25f)); Luz->SetAttenuationRadius(260.f); Luz->SetCastShadows(false);
}

void ATragamonedas::Pone(int32 i, float Grados) { Rodillo(i)->SetRelativeRotation(FQuat(FVector(1.f, 0.f, 0.f), -FMath::DegreesToRadians(Grados))); }

void ATragamonedas::BeginPlay()
{
	Super::BeginPlay();
	for (int32 i = 0; i < 3; i++) { Sale[i] = FMath::RandRange(0, 7); Hasta[i] = -45.f * Sale[i]; Pone(i, Hasta[i]); }
	Espera = FMath::FRandRange(0.f, 5.f);
}

bool ATragamonedas::Jugar()
{
	if (T >= 0.f || Creditos < 1) return false;
	Creditos--; Ultimo = 0; Fiesta = 0.f; T = 0.f;
	for (int32 i = 0; i < 3; i++)
	{
		int32 q = FMath::RandRange(0, 22), s = 0; while (q >= Peso[s]) q -= Peso[s++];
		Sale[i] = s; Desde[i] = FMath::Fmod(Hasta[i], 360.f); Hasta[i] = -45.f * s; while (Hasta[i] < Desde[i]) Hasta[i] += 360.f; Hasta[i] += 360.f * (4 + 2 * i); Frenado[i] = false;
	}
	if (SonidoGiro) UGameplayStatics::PlaySoundAtLocation(this, SonidoGiro, GetActorLocation(), .6f);
	Escribe(); return true;
}

void ATragamonedas::Escribe() { Letrero->SetText(FText::FromString(FString::Printf(TEXT("CREDITS %d    WIN %d"), Creditos, Ultimo))); }

void ATragamonedas::Tick(float Dt)
{
	Super::Tick(Dt);
	APlayerController* PC = GetWorld()->GetFirstPlayerController(); APawn* P = PC ? PC->GetPawn() : nullptr; bool Junto = false;
	if (P)
	{
		const FVector D = GetActorTransform().InverseTransformPosition(P->GetActorLocation());               // el frente de la máquina es +Y
		Junto = FMath::Abs(D.X + 7.f) < 52.f && D.Y > 20.f && D.Y < 170.f && FMath::Abs(D.Z) < 260.f;
	}
	if (Junto != Cerca) { Cerca = Junto; if (Junto) Escribe(); else Letrero->SetText(FText::GetEmpty()); }
	if (Junto)
	{
		if (GEngine) GEngine->AddOnScreenDebugMessage(777, 0.f, FColor(255, 210, 90), T >= 0.f ? TEXT("...") : Creditos > 0 ? TEXT("Press E to spin") : TEXT("Out of credits"), true, FVector2D(1.6f, 1.6f));
		if (PC->WasInputKeyJustPressed(EKeys::E) || PC->WasInputKeyJustPressed(EKeys::LeftMouseButton)) Jugar();
	}
	if (CVarSolas.GetValueOnGameThread() && T < 0.f && (Espera -= Dt) <= 0.f) { Espera = FMath::FRandRange(1.f, 6.f); Creditos = FMath::Max(Creditos, 50); Jugar(); }
	if (T >= 0.f)
	{
		T += Dt; bool Todos = true;
		for (int32 i = 0; i < 3; i++)
		{
			const float Dura = 1.3f + .55f * i, x = FMath::Min(T / Dura, 1.f); Pone(i, FMath::Lerp(Desde[i], Hasta[i], 1.f - FMath::Pow(1.f - x, 1.7f)));
			if (x < 1.f) Todos = false; else if (!Frenado[i]) { Frenado[i] = true; if (SonidoFreno) UGameplayStatics::PlaySoundAtLocation(this, SonidoFreno, GetActorLocation(), .5f); }
		}
		if (Todos)
		{
			T = -1.f; Ultimo = Pago(Sale[0], Sale[1], Sale[2]); Creditos += Ultimo; if (Cerca) Escribe();
			if (Ultimo > 0) { Fiesta = Ultimo >= 20 ? 5.f : 1.8f; if (SonidoPremio) UGameplayStatics::PlaySoundAtLocation(this, SonidoPremio, GetActorLocation(), Ultimo >= 20 ? 1.f : .5f); }
		}
	}
	if (Fiesta > 0.f) { Fiesta -= Dt; Luz->SetIntensity(Fiesta > 0.f && FMath::Fmod(Fiesta, .24f) > .12f ? 2500.f : 0.f); }
}
