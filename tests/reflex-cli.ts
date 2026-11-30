import { spawn, ChildProcess } from "child_process";
import * as readline from "readline";

export interface IntrospectionAction {
  name: string;
  schema: Record<string, string> | null;
}

export interface IntrospectionNode {
  name: string;
  state: Record<string, unknown>;
  actions: IntrospectionAction[];
}

export interface BridgeResponse {
  status: "ok" | "error";
  focusedNode?: IntrospectionNode;
  error?: string;
}

export class ReflexBridge {
  private proc: ChildProcess;
  private rl: readline.Interface;
  private pending: Array<(res: BridgeResponse) => void> = [];

  constructor(command: string, args: string[]) {
    this.proc = spawn(command, args, { stdio: ["pipe", "pipe", "inherit"] });
    if (!this.proc.stdout || !this.proc.stdin) {
      throw new Error("Failed to attach stdio to headless app process.");
    }

    this.rl = readline.createInterface({ input: this.proc.stdout });
    this.rl.on("line", (line) => {
      const trimmed = line.trim();
      if (!trimmed.startsWith("{")) return;
      const resolver = this.pending.shift();
      if (resolver) {
        try {
          resolver(JSON.parse(trimmed));
        } catch {
          resolver({ status: "error", error: `Invalid JSON from app: ${trimmed}` });
        }
      }
    });
  }

  private send(request: Record<string, unknown>): Promise<BridgeResponse> {
    return new Promise((resolve) => {
      this.pending.push(resolve);
      this.proc.stdin!.write(JSON.stringify(request) + "\n");
    });
  }

  async ls(): Promise<IntrospectionNode> {
    const res = await this.send({ cmd: "ls" });
    if (res.status !== "ok" || !res.focusedNode) {
      throw new Error(res.error ?? "ls failed");
    }
    return res.focusedNode;
  }

  async do(action: string, payload?: Record<string, unknown>): Promise<IntrospectionNode> {
    const res = await this.send({ cmd: "do", action, payload });
    if (res.status !== "ok" || !res.focusedNode) {
      throw new Error(res.error ?? `do(${action}) failed`);
    }
    return res.focusedNode;
  }

  close(): void {
    this.rl.close();
    this.proc.kill();
  }
}
